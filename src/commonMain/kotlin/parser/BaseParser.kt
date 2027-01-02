package saavn.parser

import saavn.utils.Extras
import saavn.utils.convertImageUrl
import saavn.utils.ParsingJson
import dev.brahmkshatriya.echo.models.Artist
import dev.brahmkshatriya.echo.models.toImageSource
import dev.brahmkshatriya.echo.models.ItemAction
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

open class BaseParser {

    val json = ParsingJson

    // ---- JSON access helpers -------------------------------------------

    fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    fun JsonObject.int(key: String): Int? =
        str(key)?.toIntOrNull()

    fun JsonObject.long(key: String): Long? =
        str(key)?.toLongOrNull()

    fun JsonObject.obj(key: String): JsonObject? =
        this[key] as? JsonObject

    fun JsonObject.arr(key: String): JsonArray? =
        this[key] as? JsonArray

    /** Array at [key], filtered to object elements (non-objects are dropped). */
    fun JsonObject.objs(key: String): List<JsonObject> =
        arr(key)?.objects() ?: emptyList()

    fun JsonArray.objects(): List<JsonObject> =
        mapNotNull { it as? JsonObject }

    fun JsonElement.asObjectOrNull(): JsonObject? = this as? JsonObject
    fun JsonElement.asArrayOrNull(): JsonArray? = this as? JsonArray

    // ---- Shared HTML parsing ----------------------------------

    protected fun decodeHtml(input: String): String {
        var current = input
        var last: String
        do {
            last = current
            current = last
                .replace("&amp;", "&")
                .replace("&#039;", "'")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&quot;", "\"")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
        } while (current != last)
        return current
    }

    // ---- Shared artist parsing ------------------------------------------

    /**
     * Formats a JioSaavn artist role for display:
     *  - blank or "primary_artists" → null (no subtitle)
     *  - otherwise: underscores → spaces, each word capitalized
     *    ("music_composer" → "Music Composer", "singer" → "Singer")
     */
    protected fun formatRole(role: String?): String? {
        val r = role?.trim().orEmpty()
        if (r.isBlank() || r.equals("primary_artists", ignoreCase = true)) return null
        return r.replace('_', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
    }

    protected fun parseArtistFromJson(obj: JsonObject): Artist? {
        val numericId = obj.str("id") ?: obj.str("artistId") ?: ""
        val permaUrl = obj.str("perma_url")
            ?: obj.obj("urls")?.str("overview")
            ?: ""
        return Artist(
            id = numericId,
            name = decodeHtml(obj.str("name") ?: obj.str("title") ?: ""),
            cover = convertImageUrl(obj.str("image") ?: obj.str("image_url"))
                .takeIf { it.isNotBlank() }?.toImageSource(),
            subtitle = formatRole(obj.str("subtitle") ?: obj.str("role")),
            extras = mapOf(Extras.PERMA_URL to permaUrl),
            actions = setOf(ItemAction.Share, ItemAction.Save, ItemAction.Follow),
        )
    }

    /**
     * Parses artist entries, deduplicating by id and combining multiple roles
     * (e.g. "singer", "music") into a comma-separated subtitle.
     *
     * Roles are formatted via [formatRole] (so "primary_artists" is dropped and
     * "music" becomes "Music"). A single occurrence keeps its formatted role; multiple
     * occurrences become `"Role1, Role2, ..."`.
     */
    protected fun parseArtistEntries(entries: List<JsonObject>): List<Artist> {
        return entries
            .groupBy { it.str("id") }
            .mapNotNull { (_, occurrences) ->
                val first = parseArtistFromJson(occurrences.first()) ?: return@mapNotNull null
                val roles = occurrences
                    .mapNotNull { formatRole(it.str("role")) }
                    .distinct()
                val merged = roles.joinToString(", ")
                first.copy(subtitle = merged.ifBlank { first.subtitle })
            }
    }

    /** Primary artists only (`artistMap.primary_artists`). */
    protected fun parsePrimaryArtists(artistMap: JsonObject?): List<Artist> {
        val primary = artistMap?.arr("primary_artists") ?: return emptyList()
        return primary.objects().mapNotNull(::parseArtistFromJson)
    }

    /** All artists: primary + featured + artists, deduped with merged roles. */
    fun parseAllArtists(artistMap: JsonObject?): List<Artist> {
        if (artistMap == null) return emptyList()
        val primary = artistMap.objs("primary_artists")
        val featured = artistMap.objs("featured_artists")
        val all = artistMap.objs("artists")
        return parseArtistEntries(primary + featured + all)
    }

    /** Re-parse a serialized `artistMap` string stashed in `Track.extras`. */
    fun parseAllArtistsFromExtras(artistMapJson: String?): List<Artist> {
        if (artistMapJson.isNullOrBlank()) return emptyList()
        return try {
            parseAllArtists(json.parseToJsonElement(artistMapJson).jsonObject)
        } catch (e: Exception) {
            emptyList()
        }
    }

    protected fun parseModuleLanguage(response: JsonObject, moduleKey: String): String? =
        response.obj("modules")
            ?.obj(moduleKey)
            ?.obj("source_params")
            ?.str("entity_language")
}
