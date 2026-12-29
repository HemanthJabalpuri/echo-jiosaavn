package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.toFeedPage
import saavn.api.ArtistApi
import saavn.parser.AlbumParser
import saavn.parser.ArtistParser
import saavn.parser.PlaylistParser
import saavn.parser.TrackParser

private const val ARTIST_SONGS_PREFIX = "artist_songs:"
private const val ARTIST_ALBUMS_PREFIX = "artist_albums:"

fun EchoScope<StandardFeedItem>.jioSaavnFeeds() {
    val trackParser = TrackParser()
    val albumParser = AlbumParser(trackParser)
    val playlistParser = PlaylistParser(trackParser)
    val artistParser = ArtistParser(trackParser, albumParser, playlistParser)
    val artistApi = ArtistApi(http, log)

    feeds {
        feed { ref ->
            val id = ref.id
            val isSongs = id.startsWith(ARTIST_SONGS_PREFIX)
            val isAlbums = id.startsWith(ARTIST_ALBUMS_PREFIX)

            if (isSongs || isAlbums) {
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
                        artistParser.parseArtistMoreSongs(
                            artistApi.getMoreSongs(artistId, page, category)
                        ).map { StandardFeedItem.Media(it) }
                    } else {
                        artistParser.parseArtistMoreAlbums(
                            artistApi.getMoreAlbums(artistId, page, category)
                        ).map { StandardFeedItem.Media(it) }
                    }

                    val next = if (items.isNotEmpty()) (page + 1).toString() else null
                    items.toFeedPage(nextCursor = next)
                }
            } else {
                page { _, _ -> emptyList<StandardFeedItem>().toFeedPage() }
            }
        }
    }
}
