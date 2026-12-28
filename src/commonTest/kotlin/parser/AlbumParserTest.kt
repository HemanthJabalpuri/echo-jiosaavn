package saavn.parser

import saavn.utils.getToken
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AlbumParserTest {

    private val trackParser = TrackParser()
    private val parser = AlbumParser(trackParser)

    private val albumSample = """
    {
      "id": "99999",
      "title": "Night Drive",
      "subtitle": "Nova",
      "image": "https://c.saavncdn.com/album/cover-150x150.jpg",
      "perma_url": "https://www.jiosaavn.com/album/night-drive/abc123",
      "year": "2024",
      "language": "hindi",
      "explicit_content": "0",
      "more_info": {
        "song_count": "10",
        "artistMap": {
          "primary_artists": [
            {
              "id": "111",
              "name": "Nova",
              "image": "https://c.saavncdn.com/artist/111-50x50.jpg",
              "perma_url": "https://www.jiosaavn.com/artist/nova/111"
            }
          ]
        }
      },
      "list": [
        {
          "id": "38682222",
          "title": "Midnight &amp; Rain",
          "image": "https://c.saavncdn.com/abc/cover-150x150.jpg",
          "perma_url": "https://www.jiosaavn.com/song/midnight/abc",
          "more_info": { "duration": "215" }
        }
      ]
    }
    """.trimIndent()

    @Test
    fun parsesAlbumDetails() {
        val obj = Json.parseToJsonElement(albumSample).jsonObject
        val album = parser.parseAlbumToAlbum(obj)
        assertNotNull(album)
        assertEquals("99999", album.id)
        assertEquals("Night Drive", album.title)
        assertEquals(10L, album.trackCount)
        assertEquals("2024", album.extras["year"])
        assertEquals("hindi", album.extras["language"])
        assertEquals("abc123", album.getToken())
        assertEquals(1, album.artists.size)
        assertEquals("Nova", album.artists[0].name)

        val tracks = parser.parseAlbumTracks(obj)
        assertEquals(1, tracks.size)
        assertEquals("38682222", tracks[0].id)
    }

    @Test
    fun parsesAlbumSearchResults() {
        val response = Json.parseToJsonElement(
            """{ "results": [$albumSample] }"""
        ).jsonObject
        val albums = parser.parseAlbumResults(response)
        assertEquals(1, albums.size)
        assertEquals("99999", albums[0].id)
    }
}
