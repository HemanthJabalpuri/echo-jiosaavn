package dev.brahmkshatriya.echo.extension.parser

import dev.brahmkshatriya.echo.extension.utils.Extras
import dev.brahmkshatriya.echo.extension.utils.convertImageUrl
import dev.brahmkshatriya.echo.models.Artist
import dev.brahmkshatriya.echo.models.toImageSource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

open class BaseParser {

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    // ---- JSON access helpers -------------------------------------------

    fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    fun JsonObject.int(key: String): Int? =
        str(key)?.toIntOrNull()

    fun JsonObject.long(key: String): Long? =
        str(key)?.toLongOrNull()

    fun JsonObject.bool(key: String): Boolean? =
        str(key)?.toBooleanStrictOrNull()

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

    protected fun decodeHtml(input: String): String =
        input
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")

    // ---- Shared artist parsing ------------------------------------------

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
            subtitle = obj.str("subtitle") ?: obj.str("role"),
            extras = mapOf(Extras.PERMA_URL to permaUrl),
        )
    }

    /**
     * Parses artist entries, deduplicating by id and combining multiple roles
     * (e.g. "singer", "music") into a comma-separated subtitle.
     *
     * A single occurrence keeps its original subtitle/role; multiple occurrences
     * with different roles become `"role1, role2, ..."`.
     */
    protected fun parseArtistEntries(entries: List<JsonObject>): List<Artist> {
        return entries
            .groupBy { it.str("id") }
            .mapNotNull { (_, occurrences) ->
                val first = parseArtistFromJson(occurrences.first()) ?: return@mapNotNull null
                val roles = occurrences
                    .mapNotNull { it.str("role") }
                    .distinct()
                if (roles.size > 1) first.copy(subtitle = roles.joinToString(", ")) else first
            }
    }

    /** Primary artists only (`artistMap.primary_artists`). */
    protected fun parsePrimaryArtists(artistMap: JsonObject?): List<Artist> {
        val primary = artistMap?.arr("primary_artists") ?: return emptyList()
        return primary.objects().mapNotNull(::parseArtistFromJson)
    }

    /** All artists: primary + featured + artists, deduped with merged roles. */
    protected fun parseAllArtists(artistMap: JsonObject?): List<Artist> {
        if (artistMap == null) return emptyList()
        val primary = artistMap.arr("primary_artists")?.objects() ?: emptyList()
        val featured = artistMap.arr("featured_artists")?.objects() ?: emptyList()
        val all = artistMap.arr("artists")?.objects() ?: emptyList()
        return parseArtistEntries(primary + featured + all)
    }

    /** Non-primary artists (`artists` minus those already in `primary_artists`). */
    fun parseOtherArtists(artistMap: JsonObject?): List<Artist> {
        if (artistMap == null) return emptyList()
        val primaryIds = artistMap.arr("primary_artists")
            ?.objects()
            ?.mapNotNull { it.str("id") }
            ?.toSet()
            ?: emptySet()
        val all = artistMap.arr("artists") ?: return emptyList()
        return parseArtistEntries(
            all.objects().filterNot { it.str("id") in primaryIds }
        )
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

    /** Reconstruct "other artists" from a serialized `artistMap` string. */
    fun parseOtherArtistsFromExtras(artistMapJson: String?): List<Artist> {
        if (artistMapJson.isNullOrBlank()) return emptyList()
        return try {
            parseOtherArtists(json.parseToJsonElement(artistMapJson).jsonObject)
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
