package saavn.parser

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryParserTest {
    private val parser = LibraryParser()
    private val sample = Json.parseToJsonElement("""
    {
      "song": ["s1", "s2"],
      "album": ["a1"],
      "artist": ["ar1"],
      "playlist": [{"id": "p1", "ts": "123"}, {"id": "p2", "ts": "456"}]
    }
    """.trimIndent()).jsonObject

    @Test fun songIds() = assertEquals(listOf("s1","s2"), parser.parseSongIds(sample))
    @Test fun albumIds() = assertEquals(listOf("a1"), parser.parseAlbumIds(sample))
    @Test fun artistIds() = assertEquals(listOf("ar1"), parser.parseArtistIds(sample))
    @Test fun playlistIds() = assertEquals(listOf("p1","p2"), parser.parsePlaylistIds(sample))
}
