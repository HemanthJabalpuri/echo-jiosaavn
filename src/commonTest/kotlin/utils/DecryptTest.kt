package saavn.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DecryptTest {

    // Real encrypted_media_url from a JioSaavn song.
    private val encrypted =
        "ID2ieOjCrwfgWvL5sXl4B1ImC5QfbsDyv3Itmyjh24H3lXvZHNxNfUbh8h8+vynojQtebTzfO3xaHut9ElAG8hw7tS9a8Gtq"

    @Test
    fun decryptsToHttpsMp4() {
        val url = decryptMediaUrl(encrypted)
        assertTrue(url.startsWith("https://"), "expected https URL, got: $url")
        assertTrue(url.contains("_96.mp4"), "expected _96.mp4 in URL, got: $url")
    }

    @Test
    fun qualitySubstitutionWorksOnDecryptedUrl() {
        val url96 = decryptMediaUrl(encrypted)
        assertTrue(qualityUrl(url96, 48).endsWith("_48.mp4"))
        assertTrue(qualityUrl(url96, 96).endsWith("_96.mp4"))
        assertTrue(qualityUrl(url96, 160).endsWith("_160.mp4"))
        assertTrue(qualityUrl(url96, 320).endsWith("_320.mp4"))
        // host/path unchanged apart from the quality suffix
        assertEquals(
            url96.removeSuffix("_96.mp4"),
            qualityUrl(url96, 320).removeSuffix("_320.mp4"),
        )
    }

    @Test
    fun exactDecryptedUrl() {
        assertEquals(
            "https://aac.saavncdn.com/199/c6f372d7f53cfd407e4175b1e96e5faf_96.mp4",
            decryptMediaUrl(encrypted),
        )
    }
}
