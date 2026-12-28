package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import saavn.api.AlbumApi
import saavn.parser.AlbumParser
import saavn.parser.BaseParser
import saavn.parser.TrackParser
import saavn.utils.AlbumCache
import saavn.utils.Extras
import saavn.utils.getToken
import dev.brahmkshatriya.echo.models.Album
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.toFeedPage
import kotlinx.serialization.json.JsonObject

fun EchoScope<StandardFeedItem>.jioSaavnAlbums(cache: AlbumCache) {
    val trackParser = TrackParser()
    val albumParser = AlbumParser(trackParser)
    val api = AlbumApi(http, log)

    suspend fun details(album: Album): JsonObject {
        val token = album.getToken()
        log.info("JioSaavn: albumCache lookup token=$token hit=${cache.get(token) != null}")
        return cache.get(token) ?: api.getDetails(token).also { cache.put(token, it) }
    }

    albums {
        load { partial ->
            val response = details(partial)
            albumParser.parseAlbumDetails(response) ?: partial
        }
        tracks { album, _ ->
            val response = details(album)
            albumParser.parseAlbumTracks(response).toFeedPage()
        }
        feed { album ->
            page { _, _ ->
                val response = details(album)
                val shelves = mutableListOf<StandardFeedItem>()

                val allArtists = albumParser.parseAllArtistsFromExtras(album.extras[Extras.ARTIST_MAP])
                if (allArtists.isNotEmpty()) {
                    shelves += StandardFeedItem.Section(
                        id = "all_artists",
                        title = "Artists",
                        subtitle = "${allArtists.size} artists",
                        items = allArtists,
                    )
                }

                runCatching {
                    val reco = albumParser.parseAlbumResults(api.getAlbumReco(album.id))
                        .filter { it.id != album.id }
                    if (reco.isNotEmpty()) {
                        shelves += StandardFeedItem.Section(
                            id = "you_might_like",
                            title = "You Might Like",
                            subtitle = "${reco.size} albums",
                            items = reco,
                        )
                    }
                }

                val year = album.extras["year"]
                val language = album.extras["language"]
                if (!year.isNullOrBlank() && !language.isNullOrBlank()) {
                    runCatching {
                        val sameYear = albumParser.parseAlbumResults(
                            api.getTopAlbumsOfYear(year, language)
                        ).filter { it.id != album.id }
                        if (sameYear.isNotEmpty()) {
                            shelves += StandardFeedItem.Section(
                                id = "top_albums_year",
                                title = "Top Albums of $year",
                                subtitle = "${sameYear.size} albums",
                                items = sameYear,
                            )
                        }
                    }
                }

                shelves.toFeedPage()
            }
        }
    }
}
