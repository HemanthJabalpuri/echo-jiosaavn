package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoCredentials
import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.FeedRef
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.toFeedPage
import saavn.JioSaavnApi
import saavn.JioSaavnParser
import saavn.library.LibraryState
import saavn.storage.LocalRecentStore
import saavn.storage.LocalSavedStore

fun EchoScope<StandardFeedItem>.jioSaavnLibrary(
    api: JioSaavnApi,
    parser: JioSaavnParser,
    credentials: EchoCredentials,
    recentStore: LocalRecentStore,
    savedStore: LocalSavedStore,
    libraryState: LibraryState,
) {
    val creds = credentials
    library {
        feed {
            tabs("local" to "Local", "jiosaavn" to "JioSaavn")
            page { tab, _ ->
                when (tab?.id) {
                    "jiosaavn" -> if (creds.get("cookie") == null) {
                        emptyList<StandardFeedItem>().toFeedPage()
                    } else {
                        buildJioSaavnShelves(api, parser, libraryState)
                    }
                    else -> buildLocalShelves(recentStore, savedStore)
                }
            }
        }
    }
}

private suspend fun buildLocalShelves(
    recentStore: LocalRecentStore,
    savedStore: LocalSavedStore,
): dev.brahmkshatriya.echo.models.FeedPage<StandardFeedItem> {
    val shelves = mutableListOf<StandardFeedItem>()
    val recent = recentStore.tracks
    if (recent.isNotEmpty()) {
        shelves += StandardFeedItem.TrackList(id = "recently_played", title = "Recently Played", tracks = recent)
    }
    if (savedStore.tracks.isNotEmpty()) {
        shelves += StandardFeedItem.TrackList(id = "saved_tracks", title = "Saved Tracks", tracks = savedStore.tracks)
    }
    if (savedStore.albums.isNotEmpty()) {
        shelves += StandardFeedItem.Section(id = "saved_albums", title = "Saved Albums", items = savedStore.albums)
    }
    if (savedStore.artists.isNotEmpty()) {
        shelves += StandardFeedItem.Section(id = "saved_artists", title = "Saved Artists", items = savedStore.artists)
    }
    if (savedStore.playlists.isNotEmpty()) {
        shelves += StandardFeedItem.Section(id = "saved_playlists", title = "Saved Playlists", items = savedStore.playlists)
    }
    return shelves.toFeedPage()
}

private suspend fun buildJioSaavnShelves(
    api: JioSaavnApi,
    parser: JioSaavnParser,
    libraryState: LibraryState,
): dev.brahmkshatriya.echo.models.FeedPage<StandardFeedItem> {
    val library = runCatching { api.library.getAll() }.getOrNull()
        ?: return emptyList<StandardFeedItem>().toFeedPage()
    libraryState.updateFrom(library)
    val shelves = mutableListOf<StandardFeedItem>()
    val n = LIBRARY_BATCH_SIZE

    val songIds = parser.library.parseSongIds(library).asReversed()
    if (songIds.isNotEmpty()) {
        val preview = fetchLibrarySongs(api, parser, songIds.take(n))
        if (preview.isNotEmpty()) {
            shelves += StandardFeedItem.TrackList(
                id = "saavn_liked_tracks",
                title = "Liked Songs",
                subtitle = "${songIds.size} items",
                tracks = preview,
                more = if (songIds.size > n) FeedRef(
                    id = "library_more:song", title = "Liked Songs",
                ) else null,
            )
        }
    }
    val albumIds = parser.library.parseAlbumIds(library).asReversed()
    if (albumIds.isNotEmpty()) {
        val preview = fetchLibraryAlbums(api, parser, albumIds.take(n))
        if (preview.isNotEmpty()) {
            shelves += StandardFeedItem.Section(
                id = "saavn_liked_albums",
                title = "Liked Albums",
                subtitle = "${albumIds.size} items",
                items = preview,
                more = if (albumIds.size > n) FeedRef(
                    id = "library_more:album", title = "Liked Albums",
                ) else null,
            )
        }
    }
    val artistIds = parser.library.parseArtistIds(library).asReversed()
    if (artistIds.isNotEmpty()) {
        val preview = fetchLibraryArtists(api, parser, artistIds.take(n))
        if (preview.isNotEmpty()) {
            shelves += StandardFeedItem.Section(
                id = "saavn_followed_artists",
                title = "Followed Artists",
                subtitle = "${artistIds.size} items",
                items = preview,
                more = if (artistIds.size > n) FeedRef(
                    id = "library_more:artist", title = "Followed Artists",
                ) else null,
            )
        }
    }
    val playlistIds = parser.library.parsePlaylistIds(library).asReversed()
    if (playlistIds.isNotEmpty()) {
        val preview = fetchLibraryPlaylists(api, parser, playlistIds.take(n))
        if (preview.isNotEmpty()) {
            shelves += StandardFeedItem.Section(
                id = "saavn_playlists",
                title = "Playlists",
                subtitle = "${playlistIds.size} items",
                items = preview,
                more = if (playlistIds.size > n) FeedRef(
                    id = "library_more:playlist", title = "Playlists",
                ) else null,
            )
        }
    }
    return shelves.toFeedPage()
}
