package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.toFeedPage
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import saavn.api.AlbumApi
import saavn.api.PlaylistApi
import saavn.api.TrackApi
import saavn.api.ArtistApi
import saavn.parser.AlbumParser
import saavn.parser.PlaylistParser
import saavn.parser.TrackParser
import saavn.parser.ArtistParser

private const val ALL_LIMIT = 10
private const val TAB_LIMIT = 20

fun EchoScope<StandardFeedItem>.jioSaavnSearch() {
    val trackParser = TrackParser()
    val albumParser = AlbumParser(trackParser)
    val playlistParser = PlaylistParser(trackParser)
    val artistParser = ArtistParser(trackParser, albumParser, playlistParser)
    val trackApi = TrackApi(http, log)
    val albumApi = AlbumApi(http, log)
    val playlistApi = PlaylistApi(http, log)
    val artistApi = ArtistApi(http, log)

    search {
        feed { query ->
            tabs(
                "all" to "All",
                "songs" to "Songs",
                "albums" to "Albums",
                "artists" to "Artists",
                "playlists" to "Playlists",
            )
            page { tab, cursor ->
                if (query.isBlank()) return@page emptyList<StandardFeedItem>().toFeedPage()
                val page = cursor?.toIntOrNull() ?: 1

                when (tab?.id) {
                    "songs" -> {
                        val tracks = trackParser.parseSongSearchResults(
                            trackApi.search(query, page, TAB_LIMIT)
                        )
                        val next = if (tracks.size >= TAB_LIMIT) (page + 1).toString() else null
                        tracks.map { StandardFeedItem.Media(it) }.toFeedPage(nextCursor = next)
                    }

                    "albums" -> {
                        val albums = albumParser.parseAlbumResults(
                            albumApi.search(query, page, TAB_LIMIT)
                        )
                        val next = if (albums.size >= TAB_LIMIT) (page + 1).toString() else null
                        albums.map { StandardFeedItem.Media(it) }.toFeedPage(nextCursor = next)
                    }

                    "playlists" -> {
                        val playlists = playlistParser.parsePlaylistResults(
                            playlistApi.search(query, page, TAB_LIMIT)
                        )
                        val next = if (playlists.size >= TAB_LIMIT) (page + 1).toString() else null
                        playlists.map { StandardFeedItem.Media(it) }.toFeedPage(nextCursor = next)
                    }

                    "artists" -> {
                        val artists = artistParser.parseArtistSearchResults(
                            artistApi.search(query, page, TAB_LIMIT)
                        )
                        val next = if (artists.size >= TAB_LIMIT) (page + 1).toString() else null
                        artists.map { StandardFeedItem.Media(it) }.toFeedPage(nextCursor = next)
                    }

                    else -> allSearch(
                        query, trackApi, albumApi, playlistApi, artistApi,
                        trackParser, albumParser, playlistParser, artistParser
                    )
                }
            }
        }
    }
}

private suspend fun allSearch(
    query: String,
    trackApi: TrackApi,
    albumApi: AlbumApi,
    playlistApi: PlaylistApi,
    artistApi: ArtistApi,
    trackParser: TrackParser,
    albumParser: AlbumParser,
    playlistParser: PlaylistParser,
    artistParser: ArtistParser
): dev.brahmkshatriya.echo.models.FeedPage<StandardFeedItem> = coroutineScope {
    val songsDeferred = async {
        runCatching {
            trackParser.parseSongSearchResults(trackApi.search(query, 1, ALL_LIMIT))
        }.getOrElse { emptyList() }
    }
    val albumsDeferred = async {
        runCatching {
            albumParser.parseAlbumResults(albumApi.search(query, 1, ALL_LIMIT))
        }.getOrElse { emptyList() }
    }
    val playlistsDeferred = async {
        runCatching {
            playlistParser.parsePlaylistResults(playlistApi.search(query, 1, ALL_LIMIT))
        }.getOrElse { emptyList() }
    }
    val artistsDeferred = async {
        runCatching {
            artistParser.parseArtistSearchResults(artistApi.search(query, 1, ALL_LIMIT))
        }.getOrElse { emptyList() }
    }

    val songs = songsDeferred.await()
    val albums = albumsDeferred.await()
    val playlists = playlistsDeferred.await()
    val artists = artistsDeferred.await()

    val shelves = mutableListOf<StandardFeedItem>()
    if (songs.isNotEmpty()) {
        shelves += StandardFeedItem.Section(
            id = "search_songs",
            title = "Songs",
            items = songs,
        )
    }
    if (albums.isNotEmpty()) {
        shelves += StandardFeedItem.Section(
            id = "search_albums",
            title = "Albums",
            items = albums,
        )
    }
    if (playlists.isNotEmpty()) {
        shelves += StandardFeedItem.Section(
            id = "search_playlists",
            title = "Playlists",
            items = playlists,
        )
    }
    if (artists.isNotEmpty()) {
        shelves += StandardFeedItem.Section(
            id = "search_artists",
            title = "Artists",
            items = artists,
        )
    }

    shelves.toFeedPage()
}
