package saavn.parser

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

class LibraryParser : BaseParser() {

    private fun parseIds(library: JsonObject, type: String): List<String> {
        val entries = library.arr(type) ?: return emptyList()
        return when (type) {
            "playlist" -> entries.objects().mapNotNull { it.str("id") }
            else -> entries.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        }
    }

    fun parseSongIds(library: JsonObject): List<String> = parseIds(library, "song")
    fun parseAlbumIds(library: JsonObject): List<String> = parseIds(library, "album")
    fun parseArtistIds(library: JsonObject): List<String> = parseIds(library, "artist")
    fun parsePlaylistIds(library: JsonObject): List<String> = parseIds(library, "playlist")
}
