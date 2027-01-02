package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import saavn.JioSaavnApi
import saavn.JioSaavnParser
import saavn.JioSaavnCache
import saavn.utils.Extras
import saavn.utils.getToken
import dev.brahmkshatriya.echo.models.Album
import dev.brahmkshatriya.echo.models.FeedItem
import dev.brahmkshatriya.echo.models.toFeedPage
import kotlinx.serialization.json.JsonObject

fun EchoScope.jioSaavnAlbums(
    api: JioSaavnApi,
    parser: JioSaavnParser,
    cache: JioSaavnCache,
) {

    suspend fun details(album: Album): JsonObject {
        val token = album.getToken()
        log.info("JioSaavn: albumCache lookup token=$token hit=${cache.album.get(token) != null}")
        return cache.album.get(token) ?: api.album.getDetails(token).also { cache.album.put(token, it) }
    }

    albums {

        load { partial ->
            val response = details(partial)
            parser.album.parseAlbumDetails(response) ?: partial
        }

        tracks { album, _ ->
            val response = details(album)
            parser.album.parseAlbumTracks(response).toFeedPage()
        }

        feed { album ->
            tabs(
                "artists" to "Artists",
                "you_might_like" to "You Might Like",
                "top_year" to "Top Albums of ${album.extras["year"].orEmpty()}",
                "trending" to "Trending",
            )

            page { tab, _ ->
                val tabId = tab?.id ?: "artists"
                val itemKey = "album:${album.id}"
                cache.feed.get(itemKey, tabId)?.let { return@page it.toFeedPage() }
                val shelves = mutableListOf<FeedItem>()
                when (tabId) {
                    "artists" -> {
                        val allArtists = parser.album.parseAllArtistsFromExtras(album.extras[Extras.ARTIST_MAP])
                        if (allArtists.isNotEmpty()) {
                            shelves += FeedItem.Section(
                                id = "all_artists",
                                title = "Artists",
                                subtitle = "${allArtists.size} artists",
                                items = allArtists.map { FeedItem.Media(it) },
                            )
                        }
                    }
                    "you_might_like" -> {
                        runCatching {
                            val reco = parser.album.parseAlbumResults(api.album.getAlbumReco(album.id))
                                .filter { it.id != album.id }
                            if (reco.isNotEmpty()) {
                                shelves += FeedItem.Section(
                                    id = "you_might_like",
                                    title = "You Might Like",
                                    subtitle = "${reco.size} albums",
                                    items = reco.map { FeedItem.Media(it) },
                                )
                            }
                        }
                    }
                    "top_year" -> {
                        val year = album.extras["year"]
                        val language = album.extras["language"]
                        if (!year.isNullOrBlank() && !language.isNullOrBlank()) {
                            runCatching {
                                val sameYear = parser.album.parseAlbumResults(
                                    api.album.getTopAlbumsOfYear(year, language)
                                ).filter { it.id != album.id }
                                if (sameYear.isNotEmpty()) {
                                    shelves += FeedItem.Section(
                                        id = "top_albums_year",
                                        title = "Top Albums of $year",
                                        subtitle = "${sameYear.size} albums",
                                        items = sameYear.map { FeedItem.Media(it) },
                                    )
                                }
                            }
                        }
                    }
                    "trending" -> {
                        runCatching {
                            val language = parser.album.parseTrendingLanguage(api.album.getDetails(album.getToken()))
                            if (!language.isNullOrBlank()) {
                                val trending = parser.album.parseAlbumResults(
                                    api.home.getTrending("album", language)
                                ).filter { it.id != album.id }
                                if (trending.isNotEmpty()) {
                                    shelves += FeedItem.Section(
                                        id = "trending_albums",
                                        title = "Trending Albums",
                                        subtitle = "${trending.size} albums",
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
    }
}
