package saavn.parser

import dev.brahmkshatriya.echo.models.Artist
import dev.brahmkshatriya.echo.models.ItemAction
import dev.brahmkshatriya.echo.models.Playlist
import dev.brahmkshatriya.echo.models.Track
import dev.brahmkshatriya.echo.models.toImageSource
import kotlinx.serialization.json.JsonObject
import saavn.utils.Extras
import saavn.utils.convertImageUrl

class PlaylistParser(
    private val trackParser: TrackParser,
) : BaseParser() {

    fun parsePlaylistToPlaylist(obj: JsonObject): Playlist? {
        val id = obj.str("id") ?: return null

        val image = obj.str("image") ?: ""
        val songCount = obj.str("list_count")?.toLongOrNull()?.takeIf { it > 0 }
        val moreInfo = obj.obj("more_info")

        return Playlist(
            id = id,
            title = decodeHtml(obj.str("title") ?: ""),
            cover = convertImageUrl(image).takeIf { it.isNotBlank() }?.toImageSource(),
            trackCount = songCount,
            subtitle = decodeHtml(obj.str("subtitle") ?: ""),
            isPrivate = moreInfo?.str("share") == "0",
            artists = parsePlaylistArtists(obj),
            actions = setOf(ItemAction.Share, ItemAction.Save, ItemAction.Follow),
            extras = mapOf(
                Extras.PERMA_URL to (obj.str("perma_url") ?: ""),
                "uid" to (moreInfo?.str("uid") ?: ""),
                "contents" to (moreInfo?.str("contents") ?: ""),
            ),
        )
    }

    fun parsePlaylistTracks(obj: JsonObject): List<Track> {
        val list = obj.arr("list") ?: return emptyList()
        return list.objects().mapNotNull(trackParser::parseSongToTrack)
    }

    fun parsePlaylistResults(obj: JsonObject): List<Playlist> =
        obj.arr("results")?.objects()?.mapNotNull(::parsePlaylistToPlaylist) ?: emptyList()

    fun parsePlaylistDetails(obj: JsonObject): Playlist? = try {
        parsePlaylistToPlaylist(obj)
    } catch (e: Exception) {
        null
    }

    /** Artists credited to a playlist (`response.more_info.artists`), deduped by id. */
    fun parsePlaylistArtists(response: JsonObject): List<Artist> {
        val artists = response.obj("more_info")?.arr("artists") ?: return emptyList()
        return artists.objects()
            .distinctBy { it.str("id") }
            .mapNotNull(::parseArtistFromJson)
    }

    fun parseTrendingLanguage(response: JsonObject): String? =
        parseModuleLanguage(response, "currentlyTrendingPlaylists")

    fun parseCreatedPlaylist(response: JsonObject): Playlist? {
        val details = response.obj("details") ?: return null
        return parsePlaylistToPlaylist(details)?.copy(isEditable = true)
    }

}
