package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import saavn.JioSaavnApi
import saavn.JioSaavnParser
import saavn.JioSaavnCache
import saavn.utils.Extras
import saavn.utils.decryptMediaUrl
import saavn.utils.getToken
import saavn.utils.qualityUrl
import dev.brahmkshatriya.echo.models.FeedItem
import dev.brahmkshatriya.echo.models.toFeedPage
import dev.brahmkshatriya.echo.models.toStreamMedia

fun EchoScope.jioSaavnTracks(
    api: JioSaavnApi,
    parser: JioSaavnParser,
    cache: JioSaavnCache,
) {

    tracks {

        load { partial ->
            val token = partial.getToken()
            val response = cache.track.get(token)
                ?: api.track.getDetails(token).also { cache.track.put(token, it) }
            parser.track.parseSongDetails(response).firstOrNull() ?: partial
        }

        stream { _, streamable ->
            val encrypted = streamable.extras["encryptedMediaUrl"]
                ?: throw Exception("No encryptedMediaUrl in streamable ${streamable.id}")
            val url96 = decryptMediaUrl(encrypted)
            qualityUrl(url96, streamable.quality).toStreamMedia()
        }

        feed { track ->
            tabs(
                "artists" to "All Artists",
                "similar" to "Similar Tracks",
                "album" to "More from Album",
            )
            page { tab, _ ->
                val tabId = tab?.id ?: "artists"
                val itemKey = "track:${track.id}"
                cache.feed.get(itemKey, tabId)?.let { return@page it.toFeedPage() }
                val shelves = mutableListOf<FeedItem>()
                when (tabId) {
                    "artists" -> {
                        val artists = parser.track.parseAllArtistsFromExtras(track.extras[Extras.ARTIST_MAP])
                        if (artists.isNotEmpty()) {
                            shelves += FeedItem.Section(
                                id = "artists",
                                title = "Artists",
                                subtitle = "${artists.size} artists",
                                items = artists.map { FeedItem.Media(it) },
                            )
                        }
                    }

                    "similar" -> {
                        runCatching {
                            val stationId = parser.radio.parseStationId(api.radio.createSongStation(track.id))
                            if (stationId != null) {
                                val songs = parser.radio.parseSongSuggestions(
                                    api.radio.getSongSuggestions(stationId, limit = 20)
                                ).filter { it.id != track.id }
                                if (songs.isNotEmpty()) {
                                    shelves += FeedItem.Section(
                                        id = "similar_tracks",
                                        title = "Similar Tracks",
                                        subtitle = "You might also like",
                                        items = songs.map { FeedItem.Media(it) },
                                        //layout = SectionLayout.Vertical,
                                    )
                                }
                            }
                        }
                    }

                    "album" -> {
                        val album = track.album
                        if (album != null) {
                            runCatching {
                                val token = album.getToken()
                                val response = cache.album.get(token)
                                    ?: api.album.getDetails(token).also { cache.album.put(token, it) }
                                val otherTracks = parser.album.parseAlbumTracks(response)
                                    .filter { it.id != track.id }
                                if (otherTracks.isNotEmpty()) {
                                    shelves += FeedItem.Section(
                                        id = "more_from_album",
                                        title = "More from ${album.title}",
                                        subtitle = "${otherTracks.size} tracks",
                                        items = otherTracks.map { FeedItem.Media(it) },
                                        //layout = SectionLayout.Vertical,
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
