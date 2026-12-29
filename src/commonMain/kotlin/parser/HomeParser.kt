package saavn.parser

import dev.brahmkshatriya.echo.models.MediaItem
import kotlinx.serialization.json.JsonObject

data class MoreInfo(
    val api: String,
    val pageParam: String,
    val sizeParam: String,
    val defaultSize: Int,
)

data class HomeSection(
    val id: String,
    val title: String,
    val subtitle: String?,
    val items: List<MediaItem>,
    val moreInfo: MoreInfo?,
)

class HomeParser(
    private val trackParser: TrackParser,
    private val albumParser: AlbumParser,
    private val artistParser: ArtistParser,
    private val playlistParser: PlaylistParser,
) : BaseParser() {

    fun parseHomeSections(response: JsonObject): List<HomeSection> {
        val modules = response.obj("modules") ?: return emptyList()

        return modules.entries
            .sortedBy { (_, module) -> module.asObjectOrNull()?.int("position") ?: 0 }
            .mapNotNull { (key, moduleElement) ->
                val module = moduleElement.asObjectOrNull() ?: return@mapNotNull null
                val title = decodeHtml(module.str("title") ?: "")
                if (title.isBlank()) return@mapNotNull null

                val sectionData = response.arr(key) ?: return@mapNotNull null
                val items = sectionData.objects().mapNotNull(::parseHomeItem)
                if (items.isEmpty()) return@mapNotNull null

                val subtitle = module.str("subtitle")
                val moreInfo = module.obj("view_more")?.let { viewMore ->
                    val api = viewMore.str("api")
                    if (!api.isNullOrBlank()) {
                        MoreInfo(
                            api = api,
                            pageParam = viewMore.str("page_param") ?: "p",
                            sizeParam = viewMore.str("size_param") ?: "n",
                            defaultSize = viewMore.int("default_size") ?: 10,
                        )
                    } else null
                }

                HomeSection(
                    id = key,
                    title = title,
                    subtitle = subtitle,
                    items = items,
                    moreInfo = moreInfo,
                )
            }
    }

    fun parseHomeItem(obj: JsonObject): MediaItem? = when (obj.str("type")) {
        "song" -> trackParser.parseSongToTrack(obj)
        "album" -> albumParser.parseAlbumToAlbum(obj)
        "playlist" -> playlistParser.parsePlaylistToPlaylist(obj)
        "artist" -> artistParser.parseArtistToArtist(obj)
        else -> null
    }

    fun parseMoreResponse(response: JsonObject): List<MediaItem> {
        val array = response.arr("results") ?: response.arr("data") ?: return emptyList()
        return array.objects().mapNotNull(::parseHomeItem)
    }
}
