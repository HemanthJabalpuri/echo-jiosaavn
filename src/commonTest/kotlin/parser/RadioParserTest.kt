package saavn.parser

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RadioParserTest {

    private val trackParser = TrackParser()
    private val parser = RadioParser(trackParser)

    @Test
    fun parsesStationId() {
        val resp = Json.parseToJsonElement("""{ "stationid": "abc123" }""").jsonObject
        assertEquals("abc123", parser.parseStationId(resp))
        assertNull(parser.parseStationId(Json.parseToJsonElement("{}").jsonObject))
    }

    @Test
    fun parsesSongSuggestions() {
        val resp = Json.parseToJsonElement("""
        {
          "stationid": "abc123",
          "1": { "song": { "id": "t1", "title": "One", "more_info": { "duration": "200" } } },
          "2": { "song": { "id": "t2", "title": "Two", "more_info": { "duration": "240" } } }
        }
        """.trimIndent()).jsonObject
        val tracks = parser.parseSongSuggestions(resp)
        assertEquals(2, tracks.size)
        assertEquals("t1", tracks[0].id)
        assertEquals("t2", tracks[1].id)
    }
}
