package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import saavn.api.AlbumApi
import saavn.api.RadioApi
import saavn.api.TrackApi
import saavn.parser.AlbumParser
import saavn.parser.RadioParser
import saavn.parser.TrackParser
import saavn.utils.Extras
import saavn.utils.decryptMediaUrl
import saavn.utils.getToken
import saavn.utils.qualityUrl
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.toFeedPage
import dev.brahmkshatriya.echo.models.toStreamMedia

fun EchoScope<StandardFeedItem>.jioSaavnTracks() {
    val parser = TrackParser()
    val api = TrackApi(http)
    val albumParser = AlbumParser(parser)
    val albumApi = AlbumApi(http)
    val radioParser = RadioParser(parser)
    val radioApi = RadioApi(http)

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
