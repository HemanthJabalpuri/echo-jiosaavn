package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.toFeedPage
import saavn.storage.LocalRecentStore
import saavn.storage.LocalSavedStore

fun EchoScope<StandardFeedItem>.jioSaavnLibrary(
    recentStore: LocalRecentStore,
    savedStore: LocalSavedStore,
) {
    library {
        feed {
            tabs("local" to "Local")
            page { _, _ ->
                val shelves = mutableListOf<StandardFeedItem>()

                val recent = recentStore.tracks
                if (recent.isNotEmpty()) {
                    shelves += StandardFeedItem.TrackList(
                        id = "recently_played",
                        title = "Recently Played",
                        tracks = recent,
                    )
                }

                if (savedStore.tracks.isNotEmpty()) {
                    shelves += StandardFeedItem.TrackList(
                        id = "saved_tracks",
                        title = "Saved Tracks",
                        tracks = savedStore.tracks,
                    )
                }
                if (savedStore.albums.isNotEmpty()) {
                    shelves += StandardFeedItem.Section(
                        id = "saved_albums",
                        title = "Saved Albums",
                        items = savedStore.albums,
                    )
                }
                if (savedStore.artists.isNotEmpty()) {
                    shelves += StandardFeedItem.Section(
                        id = "saved_artists",
                        title = "Saved Artists",
                        items = savedStore.artists,
                    )
                }
                if (savedStore.playlists.isNotEmpty()) {
                    shelves += StandardFeedItem.Section(
                        id = "saved_playlists",
                        title = "Saved Playlists",
                        items = savedStore.playlists,
                    )
                }

                shelves.toFeedPage()
            }
        }
    }
}
