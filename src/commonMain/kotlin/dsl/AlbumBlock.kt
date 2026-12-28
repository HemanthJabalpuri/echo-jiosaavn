package dev.brahmkshatriya.echo.extension.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.extension.api.AlbumApi
import dev.brahmkshatriya.echo.extension.parser.AlbumParser
import dev.brahmkshatriya.echo.extension.parser.BaseParser
import dev.brahmkshatriya.echo.extension.parser.TrackParser
import dev.brahmkshatriya.echo.extension.utils.Extras
import dev.brahmkshatriya.echo.extension.utils.getToken
import dev.brahmkshatriya.echo.models.Album
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.toFeedPage
import kotlinx.serialization.json.JsonObject

fun EchoScope<StandardFeedItem>.jioSaavnAlbums() {
    val trackParser = TrackParser()
    val albumParser = AlbumParser(trackParser)
    val api = AlbumApi(http, albumParser.json)

    albums {
        load { partial ->
            val response = api.getDetails(partial.getToken())
            albumParser.parseAlbumDetails(response) ?: partial
        }
        tracks { album, _ ->
            val response = api.getDetails(album.getToken())
            albumParser.parseAlbumTracks(response).toFeedPage()
        }
        feed { album ->
            page { _, _ ->
                val response = api.getDetails(album.getToken())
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
