package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.FeedRef
import dev.brahmkshatriya.echo.models.FeedItem
import dev.brahmkshatriya.echo.models.FeedPage
import dev.brahmkshatriya.echo.models.toFeedPage
import dev.brahmkshatriya.echo.models.toSection
import dev.brahmkshatriya.echo.models.Album
import dev.brahmkshatriya.echo.models.Artist
import dev.brahmkshatriya.echo.models.Playlist
import dev.brahmkshatriya.echo.models.Track
import saavn.JioSaavnApi
import saavn.JioSaavnParser
import saavn.cache.LibraryState
import saavn.storage.LocalRecentStore
import saavn.storage.LocalSavedStore

fun EchoScope.jioSaavnLibrary(
    api: JioSaavnApi,
    parser: JioSaavnParser,
    recentStore: LocalRecentStore,
    savedStore: LocalSavedStore,
    libraryState: LibraryState,
) {
    library {
        feed {
            tabs("local" to "Local", "jiosaavn" to "JioSaavn")
            page { tab, _ ->
                when (tab?.id) {
                    "jiosaavn" -> if (accounts.current() == null) {
                        emptyList<FeedItem>().toFeedPage()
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
): FeedPage<FeedItem> {
    val shelves = mutableListOf<FeedItem>()
    val recent = recentStore.tracks
    if (recent.isNotEmpty()) {
        shelves += recent.toSection(id = "recently_played", title = "Recently Played")
    }

    val tracks = savedStore.tracks
    if (tracks.isNotEmpty()) {
        shelves += tracks.toSection(id = "saved_tracks", title = "Saved Tracks")
    }

    val albums = savedStore.albums
    if (albums.isNotEmpty()) {
        shelves += albums.toSection(id = "saved_albums", title = "Saved Albums")
    }

    val artists = savedStore.artists
    if (artists.isNotEmpty()) {
        shelves += artists.toSection(id = "saved_artists", title = "Saved Artists")
    }

    val playlists = savedStore.playlists
    if (playlists.isNotEmpty()) {
        shelves += playlists.toSection(id = "saved_playlists", title = "Saved Playlists")
    }
    return shelves.toFeedPage()
}

private suspend fun buildJioSaavnShelves(
    api: JioSaavnApi,
    parser: JioSaavnParser,
    libraryState: LibraryState,
): FeedPage<FeedItem> {
    val library = runCatching { api.library.getAll() }.getOrNull()
        ?: return emptyList<FeedItem>().toFeedPage()
    libraryState.updateFrom(library)
    val shelves = mutableListOf<FeedItem>()
    val n = LIBRARY_BATCH_SIZE

    val songIds = parser.library.parseSongIds(library).asReversed()
    if (songIds.isNotEmpty()) {
        val preview = fetchLibrarySongs(api, parser, songIds.take(n))
        if (preview.isNotEmpty()) {
            shelves += FeedItem.Section(
                id = "saavn_liked_tracks",
                title = "Liked Songs",
                subtitle = "${songIds.size} items",
                items = preview.map { FeedItem.Media(it) },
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
            shelves += FeedItem.Section(
                id = "saavn_liked_albums",
                title = "Liked Albums",
                subtitle = "${albumIds.size} items",
                items = preview.map { FeedItem.Media(it) },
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
            shelves += FeedItem.Section(
                id = "saavn_followed_artists",
                title = "Followed Artists",
                subtitle = "${artistIds.size} items",
                items = preview.map { FeedItem.Media(it) },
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
            shelves += FeedItem.Section(
                id = "saavn_playlists",
                title = "Playlists",
                subtitle = "${playlistIds.size} items",
                items = preview.map { FeedItem.Media(it) },
                more = if (playlistIds.size > n) FeedRef(
                    id = "library_more:playlist", title = "Playlists",
                ) else null,
            )
        }
    }
    return shelves.toFeedPage()
}

internal const val LIBRARY_BATCH_SIZE = 50

internal suspend fun fetchLibrarySongs(api: JioSaavnApi, parser: JioSaavnParser, ids: List<String>): List<Track> =
    runCatching { parser.track.parseSongDetails(api.library.getDetails(ids, "song", ids.size)) }
        .getOrElse { emptyList() }

internal suspend fun fetchLibraryAlbums(api: JioSaavnApi, parser: JioSaavnParser, ids: List<String>): List<Album> =
    runCatching { parser.album.parseAlbumResults(api.library.getDetails(ids, "album", ids.size)) }
        .getOrElse { emptyList() }

internal suspend fun fetchLibraryArtists(api: JioSaavnApi, parser: JioSaavnParser, ids: List<String>): List<Artist> =
    runCatching { parser.artist.parseArtistSearchResults(api.library.getDetails(ids, "artist", ids.size)) }
        .getOrElse { emptyList() }

internal suspend fun fetchLibraryPlaylists(api: JioSaavnApi, parser: JioSaavnParser, ids: List<String>): List<Playlist> =
    runCatching { parser.playlist.parsePlaylistResults(api.library.getDetails(ids, "playlist", ids.size)) }
        .getOrElse { emptyList() }

internal suspend fun fetchLibraryIds(api: JioSaavnApi, parser: JioSaavnParser, type: String): List<String> {
    val library = runCatching { api.library.getAll() }.getOrNull() ?: return emptyList()
    return when (type) {
        "song" -> parser.library.parseSongIds(library)
        "album" -> parser.library.parseAlbumIds(library)
        "artist" -> parser.library.parseArtistIds(library)
        "playlist" -> parser.library.parsePlaylistIds(library)
        else -> emptyList()
    }.asReversed()
}
