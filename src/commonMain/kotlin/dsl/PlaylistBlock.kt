package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.dsl.EchoCredentials
import dev.brahmkshatriya.echo.models.asException
import dev.brahmkshatriya.echo.models.EchoError
import dev.brahmkshatriya.echo.models.Playlist
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.Track
import dev.brahmkshatriya.echo.models.toFeedPage
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import saavn.JioSaavnApi
import saavn.JioSaavnParser
import saavn.utils.PlaylistCache
import saavn.utils.getToken
import saavn.utils.SessionState

private const val PLAYLIST_PAGE_SIZE = 50

fun EchoScope<StandardFeedItem>.jioSaavnPlaylists(
    api: JioSaavnApi,
    parser: JioSaavnParser,
    cache: PlaylistCache,
    session: SessionState,
    credentials: EchoCredentials,
) {
    val logger = log
    val creds = credentials

    val xRequestKey by settings.text(
        key = "x_request_key",
        title = "X-Request-Key",
        default = "",
        summary = "Required for deleting JioSaavn playlists (64 hex chars)",
        secret = true,
    )

    suspend fun details(playlist: Playlist, page: Int = 1): JsonObject {
        val token = playlist.getToken()
        if (page == 1) {
            cache.get(token)?.let { return it }
            return api.playlist.getDetails(token, page = 1).also { cache.put(token, it) }
        }
        return api.playlist.getDetails(token, page = page)
    }

    playlists {
        load { partial ->
            val response = details(partial)
            parser.playlist.parsePlaylistDetails(response) ?: partial
        }

        tracks { playlist, cursor ->
            val page = cursor?.toIntOrNull() ?: 1
            val response = details(playlist, page)
            val tracks = parser.playlist.parsePlaylistTracks(response)
            val next = if (tracks.size >= PLAYLIST_PAGE_SIZE) (page + 1).toString() else null
            tracks.toFeedPage(nextCursor = next)
        }

        feed { playlist ->
            page { _, _ ->
                val shelves = mutableListOf<StandardFeedItem>()

                runCatching {
                    val reco = parser.playlist.parsePlaylistResults(api.playlist.getPlaylistReco(playlist.id))
                        .filter { it.id != playlist.id }
                    if (reco.isNotEmpty()) {
                        shelves += StandardFeedItem.Section(
                            id = "related_playlists",
                            title = "Related Playlists",
                            subtitle = "${reco.size} playlists",
                            items = reco,
                        )
                    }
                }

                runCatching {
                    val language = parser.playlist.parseTrendingLanguage(details(playlist))
                    if (!language.isNullOrBlank()) {
                        val trending = parser.playlist.parsePlaylistResults(api.home.getTrending("playlist", language))
                            .filter { it.id != playlist.id }
                        if (trending.isNotEmpty()) {
                            shelves += StandardFeedItem.Section(
                                id = "trending_albums",
                                title = "Trending Albums",
                                subtitle = "${trending.size} albums",
                                items = trending,
                            )
                        }
                    }
                }

                runCatching {
                    val response = details(playlist)   // page-1 cache hit if load ran
                    val artists = parser.playlist.parsePlaylistArtists(response)
                    if (artists.isNotEmpty()) {
                        shelves += StandardFeedItem.Section(
                            id = "playlist_artists",
                            title = "Artists",
                            subtitle = "${artists.size} artists",
                            items = artists,
                        )
                    }
                }

                shelves.toFeedPage()
            }
        }

        editing {
            editablePlaylists { track ->
                val currentUser = session.accountId ?: return@editablePlaylists emptyList()
                val response = api.playlistEdit.listMyPlaylists()
                parser.playlist.parsePlaylistResults(response)
                    .filter { it.extras["uid"] == currentUser }
                    .map { playlist ->
                        val contents = playlist.extras["contents"].orEmpty()
                        val contains = track != null &&
                            contents.split(",").any { it.trim() == track.id }
                        playlist.copy(isEditable = true) to contains
                    }
            }

            create { title, description ->
                if (description != null && description.isNotBlank()) {
                    logger.warn("JioSaavn: playlist descriptions are not supported — ignoring")
                }
                val response = api.playlistEdit.create(name = title, contents = "", share = true)
                response.requireSuccess("playlist.create")
                parser.playlist.parseCreatedPlaylist(response)
                    ?: throw EchoError.Custom("playlist_create_failed", "Failed to parse created playlist")
                        .asException()
            }

            delete { playlist ->
                val key = xRequestKey.value
                if (key.isBlank()) {
                    throw EchoError.NotSupported.asException("Deleting JioSaavn playlists requires X-Request-Key in settings")
                }
                try {
                    val response = api.playlistEdit.delete(playlist.id, key)
                    response.requireSuccess("playlist.delete")
                } finally {
                    cache.clear()
                }
            }

            editMetadata { playlist, title, description ->
                try {
                    val response = api.playlistEdit.rename(playlist.id, title)
                    response.requireSuccess("playlist.rename")
                } finally {
                    cache.clear()
                }
            }

            addTracks { playlist, _, _, newTracks ->
                requireOwned(playlist, session)
                try {
                    val response = api.playlistEdit.add(playlist.id, encodeTracks(newTracks))
                    response.requireSuccess("playlist.add")
                } finally {
                    cache.clear()
                }
            }

            removeTracks { playlist, existing, indices ->
                requireOwned(playlist, session)
                val pids = indices.mapNotNull { existing.getOrNull(it)?.id }.distinct()
                if (pids.isEmpty()) return@removeTracks
                try {
                    pids.forEach { pid -> api.playlistEdit.remove(playlist.id, pid) }
                } finally {
                    cache.clear()
                }
            }

            moveTrack { playlist, existing, fromIndex, toIndex ->
                requireOwned(playlist, session)
                if (fromIndex == toIndex) return@moveTrack
                if (fromIndex !in existing.indices || toIndex !in existing.indices) return@moveTrack
                val newOrder = existing.toMutableList()
                val moved = newOrder.removeAt(fromIndex)
                newOrder.add(toIndex, moved)
                val minN = maxOf(fromIndex, toIndex) + 1
                val pageN = ((minN + 49) / 50) * 50
                val n = minOf(pageN, existing.size)
                try {
                    val response = api.playlistEdit.save(playlist.id, n, encodeTracks(newOrder.take(n)))
                    response.requireSuccess("playlist.save")
                } finally {
                    cache.clear()
                }
            }

            editPrivacy { playlist, isPrivate ->
                requireOwned(playlist, session)
                try {
                    val response = if (isPrivate) {
                        api.playlistEdit.makePrivate(playlist.id)
                    } else {
                        api.playlistEdit.makePublic(playlist.id)
                    }
                    response.requireSuccess(
                        if (isPrivate) "playlist.makePrivate" else "playlist.makePublic",
                    )
                } finally {
                    cache.clear()
                }
            }
        }
    }
}

private fun encodeTracks(tracks: List<Track>): String =
    tracks.joinToString("^") { track ->
        "~~${track.id}~${track.extras["language"].orEmpty()}"
    }

private fun requireOwned(playlist: Playlist, session: SessionState) {
    val uid = playlist.extras["uid"].orEmpty()
    if (session.accountId == null || uid.isBlank() || uid != session.accountId) {
        throw EchoError.NotSupported.asException("Not authorized to edit this playlist")
    }
}

private fun JsonObject.requireSuccess(op: String) {
    val status = (this["status"] as? JsonPrimitive)?.contentOrNull ?: ""
    if (status != "ok" && status != "success") {
        throw EchoError.Custom("${op}_failed", "status=$status").asException()
    }
}
