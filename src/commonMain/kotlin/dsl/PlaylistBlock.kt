package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.Playlist
import dev.brahmkshatriya.echo.models.FeedItem
import dev.brahmkshatriya.echo.models.Track
import dev.brahmkshatriya.echo.models.toFeedPage
import kotlinx.serialization.json.JsonObject
import saavn.JioSaavnApi
import saavn.JioSaavnParser
import saavn.JioSaavnCache
import saavn.utils.getToken
import saavn.utils.SessionState

private const val PLAYLIST_PAGE_SIZE = 50

fun EchoScope.jioSaavnPlaylists(
    api: JioSaavnApi,
    parser: JioSaavnParser,
    cache: JioSaavnCache,
    session: SessionState,
) {
    val settings = settings

    suspend fun details(playlist: Playlist, page: Int = 1): JsonObject {
        val token = playlist.getToken()
        if (page == 1) {
            cache.playlist.get(token)?.let { return it }
            return api.playlist.getDetails(token, page = 1).also { cache.playlist.put(token, it) }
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
            val total = playlist.trackCount?.toInt()
            val next = when {
                tracks.size < PLAYLIST_PAGE_SIZE -> null  // short page → done
                total == null -> (page + 1).toString()  // no total → use the full-page heuristic
                page * PLAYLIST_PAGE_SIZE < total -> (page + 1).toString()  // more count remains
                else -> null  // reached the known total
            }
            tracks.toFeedPage(nextCursor = next)
        }

        feed { playlist ->
            tabs(
                "artists" to "Artists",
                "related" to "Related Playlists",
                "trending" to "Trending",
            )
            page { tab, _ ->
                val tabId = tab?.id ?: "artists"
                val itemKey = "playlist:${playlist.id}"
                cache.feed.get(itemKey, tabId)?.let { return@page it.toFeedPage() }
                val shelves = mutableListOf<FeedItem>()
                when (tabId) {
                    "artists" -> {
                        runCatching {
                            val response = details(playlist)          // page-1 cached getDetails
                            val artists = parser.playlist.parsePlaylistArtists(response)
                            if (artists.isNotEmpty()) {
                                shelves += FeedItem.Section(
                                    id = "playlist_artists",
                                    title = "Artists",
                                    subtitle = "${artists.size} artists",
                                    items = artists.map { FeedItem.Media(it) },
                                )
                            }
                        }
                    }
                    "related" -> {
                        runCatching {
                            val reco = parser.playlist.parsePlaylistResults(
                                api.playlist.getPlaylistReco(playlist.id)
                            ).filter { it.id != playlist.id }
                            if (reco.isNotEmpty()) {
                                shelves += FeedItem.Section(
                                    id = "related_playlists",
                                    title = "Related Playlists",
                                    subtitle = "${reco.size} playlists",
                                    items = reco.map { FeedItem.Media(it) },
                                )
                            }
                        }
                    }
                    "trending" -> {
                        runCatching {
                            val response = details(playlist)
                            val language = parser.playlist.parseTrendingLanguage(response)
                            if (!language.isNullOrBlank()) {
                                val trending = parser.playlist.parsePlaylistResults(
                                    api.home.getTrending("playlist", language)
                                ).filter { it.id != playlist.id }
                                if (trending.isNotEmpty()) {
                                    shelves += FeedItem.Section(
                                        id = "trending_playlists",
                                        title = "Trending Playlists",
                                        subtitle = "${trending.size} playlists",
                                        items = trending.map { FeedItem.Media(it) },
                                    )
                                }
                            }
                        }
                    }
                }
                if (shelves.isNotEmpty()) cache.feed.put(itemKey, tabId, shelves)
                shelves.toFeedPage()
            }
        }

        editing {
            jioSaavnEditing(api, parser, cache, session, settings)
        }
    }
}
