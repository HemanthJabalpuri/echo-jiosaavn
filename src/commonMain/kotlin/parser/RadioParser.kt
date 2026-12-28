package dev.brahmkshatriya.echo.extension.parser

import dev.brahmkshatriya.echo.models.Track
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

class RadioParser(
    private val trackParser: TrackParser,
) : BaseParser() {

    fun parseStationId(obj: JsonObject): String? =
        obj.str("stationid")

    fun parseSongSuggestions(obj: JsonObject): List<Track> {
        val songs = mutableListOf<Track>()
        for ((key, value) in obj) {
            if (key == "stationid") continue
            try {
                val songObject = value.jsonObject["song"]?.jsonObject
                if (songObject != null) {
                    trackParser.parseSongToTrack(songObject)?.let { songs += it }
                }
            } catch (e: Exception) {
                // skip malformed entry
            }
        }
        return songs
    }
}
