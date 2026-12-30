package saavn.parser

import saavn.utils.Extras
import saavn.utils.convertImageUrl
import saavn.utils.parseDateToPartial
import dev.brahmkshatriya.echo.models.Album
import dev.brahmkshatriya.echo.models.Track
import dev.brahmkshatriya.echo.models.toImageSource
import dev.brahmkshatriya.echo.models.ItemAction
import kotlinx.serialization.json.JsonObject

class AlbumParser(
    private val trackParser: TrackParser,
) : BaseParser() {

    fun parseAlbumToAlbum(obj: JsonObject): Album? {
        val id = obj.str("id") ?: return null
        val moreInfo = obj.obj("more_info")
        val artistMap = moreInfo?.obj("artistMap")

        val artists = parsePrimaryArtists(artistMap)

        val image = obj.str("image") ?: ""
        val songCount = moreInfo?.str("song_count")?.toLongOrNull()

        return Album(
            id = id,
            title = decodeHtml(obj.str("title") ?: ""),
            cover = convertImageUrl(image).takeIf { it.isNotBlank() }?.toImageSource(),
            artists = artists,
            trackCount = songCount?.takeIf { it > 0 },
            releaseDate = parseDateToPartial(obj.str("year")),
            isExplicit = obj.str("explicit_content") == "1",
            subtitle = decodeHtml(obj.str("subtitle") ?: ""),
            extras = mapOf(
                Extras.PERMA_URL to (obj.str("perma_url") ?: ""),
                Extras.ARTIST_MAP to (artistMap?.toString() ?: "{}"),
                "year" to (obj.str("year") ?: ""),
                "language" to (obj.str("language") ?: ""),
            ),
            actions = setOf(ItemAction.Share, ItemAction.Save, ItemAction.Like)
        )
    }

    fun parseAlbumTracks(obj: JsonObject): List<Track> =
        obj.arr("list")?.objects()?.mapNotNull(trackParser::parseSongToTrack) ?: emptyList()

    fun parseAlbumResults(response: JsonObject): List<Album> =
        response.arr("results")?.objects()?.mapNotNull(::parseAlbumToAlbum) ?: emptyList()

    fun parseAlbumDetails(obj: JsonObject): Album? = try {
        parseAlbumToAlbum(obj)
    } catch (e: Exception) {
        null
    }

    fun parseTrendingLanguage(response: JsonObject): String? =
        parseModuleLanguage(response, "currentlyTrending")
}
