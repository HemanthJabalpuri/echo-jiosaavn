package dev.brahmkshatriya.echo.extension.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.extension.api.AlbumApi
import dev.brahmkshatriya.echo.extension.api.RadioApi
import dev.brahmkshatriya.echo.extension.api.TrackApi
import dev.brahmkshatriya.echo.extension.parser.AlbumParser
import dev.brahmkshatriya.echo.extension.parser.RadioParser
import dev.brahmkshatriya.echo.extension.parser.TrackParser
import dev.brahmkshatriya.echo.extension.utils.Extras
import dev.brahmkshatriya.echo.extension.utils.decryptMediaUrl
import dev.brahmkshatriya.echo.extension.utils.getToken
import dev.brahmkshatriya.echo.extension.utils.qualityUrl
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.toFeedPage
import dev.brahmkshatriya.echo.models.toStreamMedia

fun EchoScope<StandardFeedItem>.jioSaavnTracks() {
    val parser = TrackParser()
    val api = TrackApi(http, parser.json)
    val albumParser = AlbumParser(parser)
    val albumApi = AlbumApi(http, albumParser.json)
    val radioParser = RadioParser(parser)
    val radioApi = RadioApi(http, radioParser.json)

    tracks {
        load { partial ->
            val response = api.getDetails(partial.id)
            parser.parseSongDetails(response).firstOrNull() ?: partial
        }

        stream { _, streamable ->
            val encrypted = streamable.extras["encryptedMediaUrl"]
                ?: throw Exception("No encryptedMediaUrl in streamable ${streamable.id}")
            val url96 = decryptMediaUrl(encrypted)
            qualityUrl(url96, streamable.quality).toStreamMedia()
        }

        feed { track ->
            page { _, _ ->
                val shelves = mutableListOf<StandardFeedItem>()

                // ---- Other Artists ----
                val otherArtists = parser.parseOtherArtistsFromExtras(
                    track.extras[Extras.ARTIST_MAP]
                )
                if (otherArtists.isNotEmpty()) {
                    shelves += StandardFeedItem.Section(
                        id = "other_artists",
                        title = "Other Artists",
                        subtitle = "${otherArtists.size} artists",
                        items = otherArtists,
                    )
                }

                // ---- Similar Tracks (radio) ----
                runCatching {
                    val stationId = radioApi.createSongStation(track.id).let(radioParser::parseStationId)
                    if (stationId != null) {
                        val resp = radioApi.getSongSuggestions(stationId, limit = 20)
                        val songs = radioParser.parseSongSuggestions(resp)
                            .filter { it.id != track.id }
                        if (songs.isNotEmpty()) {
                            shelves += StandardFeedItem.TrackList(
                                id = "similar_tracks",
                                title = "Similar Tracks",
                                subtitle = "You might also like",
                                tracks = songs,
                            )
                        }
                    }
                }

                // ---- More from Album ----
                val album = track.album
                if (album != null) {
                    runCatching {
                        val response = albumApi.getDetails(album.getToken())
                        val otherTracks = albumParser.parseAlbumTracks(response)
                            .filter { it.id != track.id }
                        if (otherTracks.isNotEmpty()) {
                            shelves += StandardFeedItem.TrackList(
                                id = "more_from_album",
                                title = "More from ${album.title}",
                                subtitle = "${otherTracks.size} tracks",
                                tracks = otherTracks,
                            )
                        }
                    }
                }

                shelves.toFeedPage()
            }
        }
    }
}
