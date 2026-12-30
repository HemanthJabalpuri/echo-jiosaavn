package saavn.dsl

import dev.brahmkshatriya.echo.models.Album
import dev.brahmkshatriya.echo.models.Artist
import dev.brahmkshatriya.echo.models.Playlist
import dev.brahmkshatriya.echo.models.Track
import saavn.JioSaavnApi
import saavn.JioSaavnParser

const val LIBRARY_BATCH_SIZE = 50

suspend fun fetchLibrarySongs(api: JioSaavnApi, parser: JioSaavnParser, ids: List<String>): List<Track> =
    runCatching { parser.track.parseSongDetails(api.library.getDetails(ids, "song", ids.size)) }
        .getOrElse { emptyList() }

suspend fun fetchLibraryAlbums(api: JioSaavnApi, parser: JioSaavnParser, ids: List<String>): List<Album> =
    runCatching { parser.album.parseAlbumResults(api.library.getDetails(ids, "album", ids.size)) }
        .getOrElse { emptyList() }

suspend fun fetchLibraryArtists(api: JioSaavnApi, parser: JioSaavnParser, ids: List<String>): List<Artist> =
    runCatching { parser.artist.parseArtistSearchResults(api.library.getDetails(ids, "artist", ids.size)) }
        .getOrElse { emptyList() }

suspend fun fetchLibraryPlaylists(api: JioSaavnApi, parser: JioSaavnParser, ids: List<String>): List<Playlist> =
    runCatching { parser.playlist.parsePlaylistResults(api.library.getDetails(ids, "playlist", ids.size)) }
        .getOrElse { emptyList() }

suspend fun fetchLibraryIds(api: JioSaavnApi, parser: JioSaavnParser, type: String): List<String> {
    val library = runCatching { api.library.getAll() }.getOrNull() ?: return emptyList()
    return when (type) {
        "song" -> parser.library.parseSongIds(library)
        "album" -> parser.library.parseAlbumIds(library)
        "artist" -> parser.library.parseArtistIds(library)
        "playlist" -> parser.library.parsePlaylistIds(library)
        else -> emptyList()
    }.asReversed()
}
