package saavn.parser

import dev.brahmkshatriya.echo.models.Album
import dev.brahmkshatriya.echo.models.Artist
import dev.brahmkshatriya.echo.models.MediaItem
import dev.brahmkshatriya.echo.models.Playlist
import dev.brahmkshatriya.echo.models.Track
import dev.brahmkshatriya.echo.models.toImageSource
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import saavn.utils.Extras
import saavn.utils.convertImageUrl

data class SearchAllResult(
    val topQuery: MediaItem?,
    val songs: List<MediaItem>,
    val albums: List<MediaItem>,
    val artists: List<MediaItem>,
    val playlists: List<MediaItem>,
)

class SearchParser : BaseParser() {

    fun parseSearchAll(response: JsonObject): SearchAllResult = SearchAllResult(
        topQuery = parseSection(response["topquery"]).firstOrNull(),
        songs = parseSection(response["songs"]),
        albums = parseSection(response["albums"]),
        artists = parseSection(response["artists"]),
        playlists = parseSection(response["playlists"]),
    )

    fun parseTopSearches(response: JsonObject): List<MediaItem> =
        response.arr("results")?.objects()?.mapNotNull(::parseSearchItem) ?: emptyList()

    private fun parseSection(element: JsonElement?): List<MediaItem> {
        val data = element?.asObjectOrNull()?.arr("data") ?: return emptyList()
        return data.objects().mapNotNull(::parseSearchItem)
    }

    private fun parseSearchItem(obj: JsonObject): MediaItem? {
        val type = obj.str("type") ?: return null
        val id = obj.str("id") ?: return null
        val permaUrl = obj.str("url")?.takeIf { it.isNotBlank() } ?: obj.str("perma_url") ?: ""

        val title = decodeHtml(obj.str("title") ?: "")
        val subtitle = decodeHtml(obj.str("description") ?: "")
        val cover = convertImageUrl(obj.str("image")).takeIf { it.isNotBlank() }?.toImageSource()
        val extras = mapOf(Extras.PERMA_URL to permaUrl)

        return when (type) {
            "song" -> Track(
                id = id,
                title = title,
                subtitle = subtitle,
                cover = cover,
                extras = extras,
            )

            "album" -> Album(
                id = id,
                title = title,
                subtitle = subtitle,
                cover = cover,
                extras = extras,
            )

            "artist" -> Artist(
                id = id,
                name = title,
                subtitle = subtitle,
                cover = cover,
                extras = extras,
            )

            "playlist" -> Playlist(
                id = id,
                title = title,
                subtitle = subtitle,
                cover = cover,
                extras = extras,
            )

            else -> null
        }
    }
}
