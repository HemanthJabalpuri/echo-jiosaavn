package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.toFeedPage
import saavn.JioSaavnApi
import saavn.JioSaavnParser
import saavn.api.ArtistApi

private const val ARTIST_SONGS_PREFIX = "artist_songs:"
private const val ARTIST_ALBUMS_PREFIX = "artist_albums:"
private const val HOME_MORE_PREFIX = "home_more:"
private const val LIBRARY_MORE_PREFIX = "library_more:"


fun EchoScope<StandardFeedItem>.jioSaavnFeeds(
    api: JioSaavnApi,
    parser: JioSaavnParser,
) {
    feeds {
        feed { ref ->
            val id = ref.id

            when {
                id.startsWith(ARTIST_SONGS_PREFIX) || id.startsWith(ARTIST_ALBUMS_PREFIX) -> {
                    val isSongs = id.startsWith(ARTIST_SONGS_PREFIX)
                    val artistId = id.removePrefix(
                        if (isSongs) ARTIST_SONGS_PREFIX else ARTIST_ALBUMS_PREFIX
                    )

                    tabs("popular" to "Popular", "latest" to "Latest")
                    page { tab, cursor ->
                        val page = cursor?.toIntOrNull() ?: 1
                        val category = if (tab?.id == "latest") {
                            ArtistApi.ArtistCategory.LATEST
                        } else {
                            ArtistApi.ArtistCategory.POPULAR
                        }

                        val items: List<StandardFeedItem> = if (isSongs) {
                            parser.artist.parseArtistMoreSongs(
                                api.artist.getMoreSongs(artistId, page, category)
                            ).map { StandardFeedItem.Media(it) }
                        } else {
                            parser.artist.parseArtistMoreAlbums(
                                api.artist.getMoreAlbums(artistId, page, category)
                            ).map { StandardFeedItem.Media(it) }
                        }

                        val next = if (items.isNotEmpty()) (page + 1).toString() else null
                        items.toFeedPage(nextCursor = next)
                    }
                }

                id.startsWith(HOME_MORE_PREFIX) -> {
                    val extras = ref.extras
                    val moreApi = extras["api"] ?: ""
                    val pageParam = extras["pageParam"] ?: "p"
                    val sizeParam = extras["sizeParam"] ?: "n"
                    val defaultSize = extras["defaultSize"]?.toIntOrNull() ?: 10
                    val language = extras["language"]

                    page { _, cursor ->
                        if (moreApi.isBlank()) return@page emptyList<StandardFeedItem>().toFeedPage()
                        val page = cursor?.toIntOrNull() ?: 1
                        val response = api.home.getMore(
                            api = moreApi,
                            page = page,
                            size = defaultSize,
                            pageParam = pageParam,
                            sizeParam = sizeParam,
                            language = language,
                        )
                        val items = parser.home.parseMoreResponse(response)
                            .map { StandardFeedItem.Media(it) }
                        val next = if (items.size >= defaultSize) (page + 1).toString() else null
                        items.toFeedPage(nextCursor = next)
                    }
                }

                id.startsWith(LIBRARY_MORE_PREFIX) -> {
                    val type = id.removePrefix(LIBRARY_MORE_PREFIX)
                    page { _, cursor ->
                        val page = cursor?.toIntOrNull() ?: 1
                        val ids = fetchLibraryIds(api, parser, type)
                        if (ids.isEmpty()) return@page emptyList<StandardFeedItem>().toFeedPage()

                        val start = (page - 1) * LIBRARY_BATCH_SIZE
                        if (start >= ids.size) return@page emptyList<StandardFeedItem>().toFeedPage()
                        val chunk = ids.subList(start, minOf(start + LIBRARY_BATCH_SIZE, ids.size))

                        val items: List<StandardFeedItem> = when (type) {
                            "song" -> fetchLibrarySongs(api, parser, chunk).map { StandardFeedItem.Media(it) }
                            "album" -> fetchLibraryAlbums(api, parser, chunk).map { StandardFeedItem.Media(it) }
                            "artist" -> fetchLibraryArtists(api, parser, chunk).map { StandardFeedItem.Media(it) }
                            "playlist" -> fetchLibraryPlaylists(api, parser, chunk).map { StandardFeedItem.Media(it) }
                            else -> emptyList()
                        }
                        val next = if (start + LIBRARY_BATCH_SIZE < ids.size) (page + 1).toString() else null
                        items.toFeedPage(nextCursor = next)
                    }
                }

                else -> {
                    page { _, _ -> emptyList<StandardFeedItem>().toFeedPage() }
                }
            }
        }
    }
}
