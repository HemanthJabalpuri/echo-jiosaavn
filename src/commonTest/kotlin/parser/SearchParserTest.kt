package saavn.parser

import dev.brahmkshatriya.echo.models.Album
import dev.brahmkshatriya.echo.models.Artist
import dev.brahmkshatriya.echo.models.Playlist
import dev.brahmkshatriya.echo.models.Track
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SearchParserTest {

    private val parser = SearchParser()

    private val sample = """
    {
      "songs": {
        "data": [
          { "type": "song", "id": "s1", "title": "Midnight &amp; Rain", "description": "Nova",
            "url": "https://www.jiosaavn.com/song/midnight/abc",
            "image": "https://c.saavncdn.com/abc/cover-150x150.jpg" }
        ]
      },
      "albums": {
        "data": [
          { "type": "album", "id": "a1", "title": "Night Drive", "description": "Nova",
            "url": "https://www.jiosaavn.com/album/night-drive/xyz", "image": "u" }
        ]
      },
      "artists": {
        "data": [
          { "type": "artist", "id": "ar1", "title": "Nova", "description": "artist",
            "url": "https://www.jiosaavn.com/artist/nova/111", "image": "u" }
        ]
      },
      "playlists": {
        "data": [
          { "type": "playlist", "id": "p1", "title": "Late Night", "description": "curator",
            "url": "https://www.jiosaavn.com/featured/late-night/AbC", "image": "u" }
        ]
      },
      "topquery": {
        "data": [
          { "type": "song", "id": "s0", "title": "Top Match", "description": "Nova",
            "url": "https://www.jiosaavn.com/song/top/zzz", "image": "u" }
        ]
      }
    }
    """.trimIndent()

    @Test
    fun parsesAllSections() {
        val result = parser.parseSearchAll(Json.parseToJsonElement(sample).jsonObject)

        assertIs<Track>(result.topQuery)
        assertEquals("Top Match", result.topQuery.title)

        assertEquals(1, result.songs.size)
        assertIs<Track>(result.songs[0])
        assertEquals("Midnight & Rain", result.songs[0].title)
        assertEquals("abc", result.songs[0].extras["perma_url"]?.substringAfterLast("/"))

        assertIs<Album>(result.albums[0])
        assertIs<Artist>(result.artists[0])
        assertIs<Playlist>(result.playlists[0])
    }
}
