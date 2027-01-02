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
        obj.objs("topSongs").mapNotNull(trackParser::parseSongToTrack)

    fun parseArtistTopAlbums(obj: JsonObject): List<Album> =
        obj.objs("topAlbums").mapNotNull(albumParser::parseAlbumToAlbum)

    fun parseArtistSingles(obj: JsonObject): List<Album> =
        obj.objs("singles").mapNotNull(albumParser::parseAlbumToAlbum)

    fun parseArtistDedicatedPlaylists(obj: JsonObject): List<Playlist> =
        obj.objs("dedicated_artist_playlist").mapNotNull(playlistParser::parsePlaylistToPlaylist)

    fun parseArtistFeaturedPlaylists(obj: JsonObject): List<Playlist> =
        obj.objs("featured_artist_playlist").mapNotNull(playlistParser::parsePlaylistToPlaylist)

    fun parseArtistSimilarArtists(obj: JsonObject): List<Artist> =
        obj.objs("similarArtists").mapNotNull(::parseArtistToArtist)

    fun parseArtistSearchResults(obj: JsonObject): List<Artist> =
        obj.objs("results").mapNotNull(::parseArtistToArtist)

    fun parseArtistDetails(obj: JsonObject): Artist? = try {
        parseArtistToArtist(obj)
    } catch (e: Exception) {
        null
    }

    fun parseArtistMoreSongs(obj: JsonObject): List<Track> =
        obj.obj("topSongs")?.objs("songs")?.mapNotNull(trackParser::parseSongToTrack).orEmpty()

    fun parseArtistMoreAlbums(obj: JsonObject): List<Album> =
        obj.obj("topAlbums")?.objs("albums")?.mapNotNull(albumParser::parseAlbumToAlbum).orEmpty()

    fun parseTopArtists(response: JsonObject): List<Artist> =
        response.objs("top_artists").mapNotNull(::parseArtistToArtist)

}
