package dev.brahmkshatriya.echo.extension.parser

import dev.brahmkshatriya.echo.extension.utils.Extras
import dev.brahmkshatriya.echo.extension.utils.convertImageUrl
import dev.brahmkshatriya.echo.extension.utils.parseDateToPartial
import dev.brahmkshatriya.echo.extension.utils.parseDurationMs
import dev.brahmkshatriya.echo.models.Album
import dev.brahmkshatriya.echo.models.Streamable
import dev.brahmkshatriya.echo.models.Track
import dev.brahmkshatriya.echo.models.toImageSource
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

class TrackParser : BaseParser() {

    fun parseSongToTrack(obj: JsonObject): Track? {
        val id = obj.str("id") ?: return null
        val moreInfo = obj.obj("more_info")
        val artistMap = moreInfo?.obj("artistMap")

        val artists = parsePrimaryArtists(artistMap)

        val albumUrl = moreInfo?.str("album_url") ?: ""
        val albumId = moreInfo?.str("album_id")?.takeIf { it.isNotBlank() }
        val albumTitle = moreInfo?.str("album") ?: ""
        val image = obj.str("image") ?: ""
        val cover = convertImageUrl(image).takeIf { it.isNotBlank() }?.toImageSource()

        val album = albumId?.let {
            Album(
                id = it,
                title = decodeHtml(albumTitle),
                cover = cover,
                label = moreInfo?.str("label"),
                isExplicit = obj.str("explicit_content") == "1",
                extras = mapOf(Extras.PERMA_URL to albumUrl),
            )
        }

        // Streamables: only emitted when the song object carries encrypted_media_url
        // (getDetails / webapi.get responses). Search results omit it → emptyList().
        val encryptedMediaUrl = moreInfo?.str("encrypted_media_url")
        val streamables = if (!encryptedMediaUrl.isNullOrBlank()) {
            listOf(48, 96, 160, 320).map { q ->
                Streamable(
                    id = "quality_$q",
                    quality = q,
                    label = "${q}kbps",
                    bitrate = q,
                    mimeType = "audio/mp4",
                    extras = mapOf(
                        "encryptedMediaUrl" to encryptedMediaUrl,
                        "trackId" to id,
                    ),
                )
            }
        } else emptyList()

        return Track(
            id = id,
            title = decodeHtml(obj.str("title") ?: ""),
            cover = cover,
            artists = artists,
            album = album,
            durationMs = parseDurationMs(moreInfo?.str("duration") ?: "0"),
            plays = obj.long("play_count"),
            releaseDate = parseDateToPartial(moreInfo?.str("release_date")),
            genres = listOfNotNull(obj.str("language")?.takeIf { it.isNotBlank() }),
            isExplicit = obj.str("explicit_content") == "1",
            subtitle = decodeHtml(obj.str("subtitle") ?: ""),
            extras = mapOf(
                Extras.PERMA_URL to (obj.str("perma_url") ?: ""),
                Extras.ARTIST_MAP to (artistMap?.toString() ?: "{}"),
                "hasLyrics" to (moreInfo?.str("has_lyrics") ?: "false"),
                "composer" to (moreInfo?.str("music") ?: ""),
                "year" to (obj.str("year") ?: ""),
                "release_date_raw" to (moreInfo?.str("release_date") ?: ""),
                "language" to (obj.str("language") ?: ""),
            ),
            streamables = streamables,
        )
    }

    fun parseSongSearchResults(obj: JsonObject): List<Track> = try {
        obj.arr("results")?.objects()?.mapNotNull(::parseSongToTrack) ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    fun parseSongDetails(obj: JsonObject): List<Track> = try {
        obj.arr("songs")?.objects()?.mapNotNull(::parseSongToTrack) ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    fun parseSongReco(obj: JsonObject): List<Track> = try {
        val songs = obj.values.firstOrNull { it is JsonArray }?.asArrayOrNull() ?: return emptyList()
        songs.objects().mapNotNull(::parseSongToTrack)
    } catch (e: Exception) {
        emptyList()
    }
}
