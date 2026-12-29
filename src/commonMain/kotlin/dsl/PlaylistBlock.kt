package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.Playlist
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.toFeedPage
import kotlinx.serialization.json.JsonObject
import saavn.JioSaavnApi
import saavn.JioSaavnParser
import saavn.utils.PlaylistCache
import saavn.utils.getToken

private const val PLAYLIST_PAGE_SIZE = 50

fun EchoScope<StandardFeedItem>.jioSaavnPlaylists(
    api: JioSaavnApi,
    parser: JioSaavnParser,
    cache: PlaylistCache,
) {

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
    }
}
