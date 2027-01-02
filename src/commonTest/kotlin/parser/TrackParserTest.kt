package saavn.parser

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TrackParserTest {

    private val sample = """
    {
      "results": [
        {
          "id": "38682222",
          "title": "Midnight &amp; Rain",
          "image": "https://c.saavncdn.com/abc/cover-150x150.jpg",
          "perma_url": "https://www.jiosaavn.com/song/midnight/abc",
          "play_count": "123456",
          "explicit_content": "0",
          "subtitle": "Nova, Echo",
          "language": "hindi",
          "year": "2024",
          "more_info": {
            "duration": "215",
            "album": "Night Drive",
            "album_id": "99999",
            "album_url": "https://www.jiosaavn.com/album/night-drive/xyz",
            "label": "Example Records",
            "release_date": "2024-05-01",
            "has_lyrics": "true",
            "music": "Nova",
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
          }
        }
      ]
    }
    """.trimIndent()

    private val parser = TrackParser()

    @Test
    fun parsesSearchResultTrack() {
        val root = Json.parseToJsonElement(sample).jsonObject
        val results = root["results"] as JsonArray
        val track = parser.parseSongToTrack(results[0].jsonObject)
        assertNotNull(track)
        assertEquals("38682222", track.id)
        assertEquals("Midnight & Rain", track.title)
        assertEquals(215_000L, track.durationMs)
        assertEquals("Night Drive", track.album?.title)
        assertEquals(1, track.artists.size)
        assertEquals("Nova", track.artists[0].name)
        assertEquals(123456L, track.plays)
        assertEquals("hindi", track.genres.first())
        assertEquals("true", track.extras["hasLyrics"])
        assertEquals("2024", track.extras["year"])
    }

    @Test
    fun mergesRolesWhenArtistAppearsTwice() {
        val artistMap = Json.parseToJsonElement("""
        {
          "artists": [
            { "id": "111", "name": "Nova", "role": "singer", "perma_url": "u1" },
            { "id": "111", "name": "Nova", "role": "music",  "perma_url": "u1" },
            { "id": "222", "name": "Echo", "role": "lyricist", "perma_url": "u2" }
          ]
        }
        """.trimIndent()).jsonObject
        val artists = (object : BaseParser() {}).parseAllArtists(artistMap)
        assertEquals(2, artists.size)
        val nova = artists.first { it.id == "111" }
        assertEquals("Singer, Music", nova.subtitle)
        val echo = artists.first { it.id == "222" }
        assertEquals("Lyricist", echo.subtitle)
    }

}
