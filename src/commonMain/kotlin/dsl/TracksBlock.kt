package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import saavn.JioSaavnApi
import saavn.JioSaavnParser
import saavn.utils.AlbumCache
import saavn.utils.TrackCache
import saavn.utils.Extras
import saavn.utils.decryptMediaUrl
import saavn.utils.getToken
import saavn.utils.qualityUrl
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.toFeedPage
import dev.brahmkshatriya.echo.models.toStreamMedia

fun EchoScope<StandardFeedItem>.jioSaavnTracks(
    api: JioSaavnApi,
    parser: JioSaavnParser,
    albumCache: AlbumCache,
    trackCache: TrackCache,
) {

    tracks {

        load { partial ->
            val token = partial.getToken()
            val response = trackCache.get(token)
                ?: api.track.getDetails(token).also { trackCache.put(token, it) }
            parser.track.parseSongDetails(response).firstOrNull() ?: partial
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
                val otherArtists = parser.track.parseOtherArtistsFromExtras(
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
                    val stationId = api.radio.createSongStation(track.id).let(parser.radio::parseStationId)
                    if (stationId != null) {
                        val resp = api.radio.getSongSuggestions(stationId, limit = 20)
                        val songs = parser.radio.parseSongSuggestions(resp)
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
                        val token = album.getToken()
                        val response = albumCache.get(token) ?: api.album.getDetails(token).also { albumCache.put(token, it) }
                        val otherTracks = parser.album.parseAlbumTracks(response)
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
