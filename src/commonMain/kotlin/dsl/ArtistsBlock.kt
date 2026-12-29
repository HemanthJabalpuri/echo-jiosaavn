package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.FeedRef
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.toFeedPage
import saavn.JioSaavnApi
import saavn.JioSaavnParser
import saavn.utils.getToken

fun EchoScope<StandardFeedItem>.jioSaavnArtists(
    api: JioSaavnApi,
    parser: JioSaavnParser,
) {

    artists {
        // Cheap: Echo calls this for every credited artist on track pages,
        // so no network call here — details are fetched in the feed.
        load { partial -> partial }

        feed { artist ->
            page { _, _ ->
                val response = api.artist.getDetails(artist.getToken())
                val shelves = mutableListOf<StandardFeedItem>()

                val topSongs = parser.artist.parseArtistTopSongs(response)
                if (topSongs.isNotEmpty()) {
                    shelves += StandardFeedItem.TrackList(
                        id = "artist_songs",
                        title = "Top Songs",
                        subtitle = "${topSongs.size} songs",
                        tracks = topSongs,
                        more = FeedRef(
                            id = "artist_songs:${artist.id}",
                            title = "Top Songs",
                            subtitle = artist.name,
                        ),
                    )
                }

                val topAlbums = parser.artist.parseArtistTopAlbums(response)
                if (topAlbums.isNotEmpty()) {
                    shelves += StandardFeedItem.Section(
                        id = "artist_albums",
                        title = "Top Albums",
                        subtitle = "${topAlbums.size} albums",
                        items = topAlbums,
                        more = FeedRef(
                            id = "artist_albums:${artist.id}",
                            title = "Top Albums",
                            subtitle = artist.name,
                        ),
                    )
                }

                val singles = parser.artist.parseArtistSingles(response)
                if (singles.isNotEmpty()) {
                    shelves += StandardFeedItem.Section(
                        id = "artist_singles",
                        title = "Singles",
                        subtitle = "${singles.size} singles",
                        items = singles,
                    )
                }

                val dedicated = parser.artist.parseArtistDedicatedPlaylists(response)
                if (dedicated.isNotEmpty()) {
                    shelves += StandardFeedItem.Section(
                        id = "artist_dedicated_playlists",
                        title = "Dedicated Playlists",
                        subtitle = "${dedicated.size} playlists",
                        items = dedicated,
                    )
                }

                val featured = parser.artist.parseArtistFeaturedPlaylists(response)
                if (featured.isNotEmpty()) {
                    shelves += StandardFeedItem.Section(
                        id = "artist_featured_playlists",
                        title = "Featured In",
                        subtitle = "${featured.size} playlists",
                        items = featured,
                    )
                }

                val similar = parser.artist.parseArtistSimilarArtists(response)
                if (similar.isNotEmpty()) {
                    shelves += StandardFeedItem.Section(
                        id = "similar_artists",
                        title = "Similar Artists",
                        subtitle = "${similar.size} artists",
                        items = similar,
                    )
                }

                shelves.toFeedPage()
            }
        }
    }
}
