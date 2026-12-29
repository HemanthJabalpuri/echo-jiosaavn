package saavn.parser

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class HomeParserTest {

    private val trackParser = TrackParser()
    private val albumParser = AlbumParser(trackParser)
    private val artistParser = ArtistParser(trackParser, albumParser, PlaylistParser(trackParser))
    private val parser = HomeParser(trackParser, albumParser, artistParser, PlaylistParser(trackParser))

    private val sample = """
    {
      "modules": {
        "new_releases": {
          "title": "New Releases",
          "subtitle": "Fresh drops",
          "position": 1,
          "view_more": { "api": "content.getAlbums", "page_param": "p", "size_param": "n", "default_size": "10" }
        },
        "top_songs": { "title": "Top Songs", "position": 2 }
      },
      "new_releases": [
        { "type": "album", "id": "a1", "title": "Night Drive", "perma_url": "u/a1" }
      ],
      "top_songs": [
        { "type": "song", "id": "t1", "title": "Midnight", "perma_url": "u/t1", "more_info": { "duration": "215" } }
      ]
    }
    """.trimIndent()

    @Test
    fun parsesSectionsSortedByPosition() {
        val sections = parser.parseHomeSections(Json.parseToJsonElement(sample).jsonObject)
        assertEquals(2, sections.size)
        assertEquals("new_releases", sections[0].id)
        assertEquals("New Releases", sections[0].title)
        assertEquals("Fresh drops", sections[0].subtitle)
        assertEquals(1, sections[0].items.size)
        assertNotNull(sections[0].moreInfo)
        assertEquals("content.getAlbums", sections[0].moreInfo!!.api)
        assertEquals("p", sections[0].moreInfo!!.pageParam)
        assertEquals("n", sections[0].moreInfo!!.sizeParam)
        assertEquals(10, sections[0].moreInfo!!.defaultSize)

        assertEquals("top_songs", sections[1].id)
        assertNull(sections[1].moreInfo)
    }
}
