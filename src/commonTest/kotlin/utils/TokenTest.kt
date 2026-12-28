package saavn.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class TokenTest {

@Test
fun extractsTokenFromPermaUrl() {
    val url = "https://www.jiosaavn.com/album/night-drive/abc123"
    assertEquals("abc123", url.extractToken())
    assertEquals("", (null as String?).extractToken())
    assertEquals("", "https://www.jiosaavn.com/album/night-drive/".extractToken())
}

}