package saavn.parser

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ArtistParserTest {

    private val trackParser = TrackParser()
    private val albumParser = AlbumParser(trackParser)
    private val playlistParser = PlaylistParser(trackParser)
    private val parser = ArtistParser(trackParser, albumParser, playlistParser)

    private fun js(s: String) = Json.parseToJsonElement(s).jsonObject

    @Test
    fun parsesArtistDetailsShelves() {
        val obj = js(
            """
            {
              "id": "568565", "name": "Nova", "perma_url": "https://www.jiosaavn.com/artist/nova/568565",
              "topSongs": [ { "id": "t1", "title": "One", "more_info": { "duration": "200" } } ],
              "topAlbums": [ { "id": "a1", "title": "Album One", "perma_url": "u/a1" } ],
              "singles": [ { "id": "a2", "title": "Single Two", "perma_url": "u/a2" } ],
              "similarArtists": [ { "id": "222", "name": "Echo" } ]
            }
            """.trimIndent()
        )
        assertEquals(1, parser.parseArtistTopSongs(obj).size)
        assertEquals("t1", parser.parseArtistTopSongs(obj)[0].id)
        assertEquals(1, parser.parseArtistTopAlbums(obj).size)
        assertEquals("Album One", parser.parseArtistTopAlbums(obj)[0].title)
        assertEquals(1, parser.parseArtistSingles(obj).size)
        assertEquals(1, parser.parseArtistSimilarArtists(obj).size)
    }

    @Test
    fun parsesSearchResults() {
        val obj = js("""{ "results": [ { "id": "1", "name": "Nova" } ] }""")
        val artists = parser.parseArtistSearchResults(obj)
        assertEquals(1, artists.size)
        assertEquals("Nova", artists[0].name)
    }

    @Test
    fun parsesMoreSongsAndAlbums() {
        val songs = js("""{ "topSongs": { "songs": [ { "id": "t1", "title": "One" } ] } }""")
        assertEquals(1, parser.parseArtistMoreSongs(songs).size)
        val albums = js("""{ "topAlbums": { "albums": [ { "id": "a1", "title": "A" } ] } }""")
        assertEquals(1, parser.parseArtistMoreAlbums(albums).size)
    }
}
