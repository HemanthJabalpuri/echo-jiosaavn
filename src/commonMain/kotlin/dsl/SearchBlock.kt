package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.dsl.SettingProperty
import dev.brahmkshatriya.echo.models.FeedItem
import dev.brahmkshatriya.echo.models.FeedPage
import dev.brahmkshatriya.echo.models.toFeedPage
import dev.brahmkshatriya.echo.models.MediaItem
import dev.brahmkshatriya.echo.models.QuickSearchItem
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import saavn.JioSaavnApi
import saavn.JioSaavnParser


private const val ALL_LIMIT = 10
private const val TAB_LIMIT = 20

fun EchoScope.jioSaavnSearch(
    api: JioSaavnApi,
    parser: JioSaavnParser,
    defaultLanguages: SettingProperty<Set<String>>
) {

    search {

        suggestions {
            load { query ->
                if (query.isBlank()) {
                    val language = defaultLanguages.value.ifEmpty { setOf("hindi") }.joinToString(",")
                    val top = runCatching { api.search.topSearches(language) }.getOrNull() ?: return@load emptyList()
                    return@load parser.search.parseTopSearches(top).map { QuickSearchItem.Media(it) }
                }

                // 1. URL detection
                val urlItem = detectUrl(query, api, parser)
                if (urlItem != null) return@load listOf(QuickSearchItem.Media(urlItem))

                // 2. Autocomplete
                val response = runCatching { api.search.all(query) }.getOrNull()
                    ?: return@load emptyList()
                val result = parser.search.parseSearchAll(response)

                buildList {
                    result.topQuery?.let { add(QuickSearchItem.Media(it)) }
                    result.songs.take(2).forEach { add(QuickSearchItem.Media(it)) }
                    result.albums.take(2).forEach { add(QuickSearchItem.Media(it)) }
                    result.artists.take(2).forEach { add(QuickSearchItem.Media(it)) }
                    result.playlists.take(2).forEach { add(QuickSearchItem.Media(it)) }
                }
            }
        }

        feed { query ->
            tabs(
                "all" to "All",
                "songs" to "Songs",
                "albums" to "Albums",
                "artists" to "Artists",
                "playlists" to "Playlists",
            )
            page { tab, cursor ->
                if (query.isBlank()) {
                    val topArtists = runCatching { api.home.topArtists() }.getOrNull()
                        ?.let { parser.artist.parseTopArtists(it) }
                        .orEmpty()
                    return@page if (topArtists.isEmpty()) {
                        emptyList<FeedItem>().toFeedPage()
                    } else {
                        listOf(
                            FeedItem.Section(
                                id = "top_artists",
                                title = "Top Artists",
                                items = topArtists.map { FeedItem.Media(it) },
                            )
                        ).toFeedPage()
                    }
                }

                val page = cursor?.toIntOrNull() ?: 1

                when (tab?.id) {
                    "songs" -> {
                        val tracks = parser.track.parseSongSearchResults(
                            api.track.search(query, page, TAB_LIMIT)
                        )
                        val next = if (tracks.size >= TAB_LIMIT) (page + 1).toString() else null
                        tracks.map { FeedItem.Media(it) }.toFeedPage(nextCursor = next)
                    }

                    "albums" -> {
                        val albums = parser.album.parseAlbumResults(
                            api.album.search(query, page, TAB_LIMIT)
                        )
                        val next = if (albums.size >= TAB_LIMIT) (page + 1).toString() else null
                        albums.map { FeedItem.Media(it) }.toFeedPage(nextCursor = next)
                    }

                    "playlists" -> {
                        val playlists = parser.playlist.parsePlaylistResults(
                            api.playlist.search(query, page, TAB_LIMIT)
                        )
                        val next = if (playlists.size >= TAB_LIMIT) (page + 1).toString() else null
                        playlists.map { FeedItem.Media(it) }.toFeedPage(nextCursor = next)
                    }

                    "artists" -> {
                        val artists = parser.artist.parseArtistSearchResults(
                            api.artist.search(query, page, TAB_LIMIT)
                        )
                        val next = if (artists.size >= TAB_LIMIT) (page + 1).toString() else null
                        artists.map { FeedItem.Media(it) }.toFeedPage(nextCursor = next)
                    }

                    else -> allSearch(query, api, parser)
                }
            }
        }
    }
}

private suspend fun allSearch(
    query: String,
    api: JioSaavnApi,
    parser: JioSaavnParser
): FeedPage<FeedItem> = coroutineScope {
    val songsDeferred = async {
        runCatching {
            parser.track.parseSongSearchResults(api.track.search(query, 1, ALL_LIMIT))
        }.getOrElse { emptyList() }
    }
    val albumsDeferred = async {
        runCatching {
            parser.album.parseAlbumResults(api.album.search(query, 1, ALL_LIMIT))
        }.getOrElse { emptyList() }
    }
    val playlistsDeferred = async {
        runCatching {
            parser.playlist.parsePlaylistResults(api.playlist.search(query, 1, ALL_LIMIT))
        }.getOrElse { emptyList() }
    }
    val artistsDeferred = async {
        runCatching {
            parser.artist.parseArtistSearchResults(api.artist.search(query, 1, ALL_LIMIT))
        }.getOrElse { emptyList() }
    }

    val songs = songsDeferred.await()
    val albums = albumsDeferred.await()
    val playlists = playlistsDeferred.await()
    val artists = artistsDeferred.await()

    val shelves = mutableListOf<FeedItem>()
    if (songs.isNotEmpty()) {
        shelves += FeedItem.Section(
            id = "search_songs",
            title = "Songs",
            items = songs.map { FeedItem.Media(it) },
        )
    }
    if (albums.isNotEmpty()) {
        shelves += FeedItem.Section(
            id = "search_albums",
            title = "Albums",
            items = albums.map { FeedItem.Media(it) },
        )
    }
    if (playlists.isNotEmpty()) {
        shelves += FeedItem.Section(
            id = "search_playlists",
            title = "Playlists",
            items = playlists.map { FeedItem.Media(it) },
        )
    }
    if (artists.isNotEmpty()) {
        shelves += FeedItem.Section(
            id = "search_artists",
            title = "Artists",
            items = artists.map { FeedItem.Media(it) },
        )
    }

    shelves.toFeedPage()
}

private suspend fun detectUrl(
    query: String,
    api: JioSaavnApi,
    parser: JioSaavnParser,
): MediaItem? {
    if (!query.contains("jiosaavn.com", ignoreCase = true)) return null

    val token = query
        .substringBefore("?")
        .substringBefore("#")
        .trimEnd('/')
        .substringAfterLast("/")
    if (token.isBlank()) return null

    return runCatching {
        when {
            query.contains("/song/") ->
                parser.track.parseSongDetails(api.track.getDetails(token)).firstOrNull()
            query.contains("/album/") ->
                parser.album.parseAlbumDetails(api.album.getDetails(token))
            query.contains("/artist/") ->
                parser.artist.parseArtistDetails(api.artist.getDetails(token))
            query.contains("/featured/") || query.contains("/s/playlist/") ->
                parser.playlist.parsePlaylistDetails(api.playlist.getDetails(token))
            else -> null
        }
    }.getOrNull()
}
