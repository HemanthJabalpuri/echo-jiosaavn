package saavn.parser

import dev.brahmkshatriya.echo.models.Album
import dev.brahmkshatriya.echo.models.Artist
import dev.brahmkshatriya.echo.models.Playlist
import dev.brahmkshatriya.echo.models.Track
import kotlinx.serialization.json.JsonObject

class ArtistParser(
    private val trackParser: TrackParser,
    private val albumParser: AlbumParser,
    private val playlistParser: PlaylistParser,
) : BaseParser() {

    fun parseArtistToArtist(obj: JsonObject): Artist? = parseArtistFromJson(obj)

    fun parseArtistTopSongs(obj: JsonObject): List<Track> =
        obj.arr("topSongs")?.objects()?.mapNotNull(trackParser::parseSongToTrack) ?: emptyList()

    fun parseArtistTopAlbums(obj: JsonObject): List<Album> =
        obj.arr("topAlbums")?.objects()?.mapNotNull(albumParser::parseAlbumToAlbum) ?: emptyList()

    fun parseArtistSingles(obj: JsonObject): List<Album> =
        obj.arr("singles")?.objects()?.mapNotNull(albumParser::parseAlbumToAlbum) ?: emptyList()

    fun parseArtistDedicatedPlaylists(obj: JsonObject): List<Playlist> =
        obj.arr("dedicated_artist_playlist")?.objects()?.mapNotNull(playlistParser::parsePlaylistToPlaylist)
            ?: emptyList()

    fun parseArtistFeaturedPlaylists(obj: JsonObject): List<Playlist> =
        obj.arr("featured_artist_playlist")?.objects()?.mapNotNull(playlistParser::parsePlaylistToPlaylist)
            ?: emptyList()

    fun parseArtistSimilarArtists(obj: JsonObject): List<Artist> =
        obj.arr("similarArtists")?.objects()?.mapNotNull(::parseArtistToArtist) ?: emptyList()

    fun parseArtistSearchResults(obj: JsonObject): List<Artist> =
        obj.arr("results")?.objects()?.mapNotNull(::parseArtistToArtist) ?: emptyList()

    fun parseArtistDetails(obj: JsonObject): Artist? = try {
        parseArtistToArtist(obj)
    } catch (e: Exception) {
        null
    }

    fun parseArtistMoreSongs(obj: JsonObject): List<Track> =
        obj.obj("topSongs")?.arr("songs")?.objects()?.mapNotNull(trackParser::parseSongToTrack)
            ?: emptyList()

    fun parseArtistMoreAlbums(obj: JsonObject): List<Album> =
        obj.obj("topAlbums")?.arr("albums")?.objects()?.mapNotNull(albumParser::parseAlbumToAlbum)
            ?: emptyList()

    fun parseTopArtists(response: JsonObject): List<Artist> =
        response.arr("top_artists")?.objects()?.mapNotNull(::parseArtistToArtist) ?: emptyList()

}
