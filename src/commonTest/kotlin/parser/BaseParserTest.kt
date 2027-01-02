package saavn.parser

import kotlin.test.Test
import kotlin.test.assertEquals

class BaseParserTest {

    // decodeHtml is protected on BaseParser — exercise it via a tiny subclass.
    private val parser = object : BaseParser() {
        fun decode(s: String): String = decodeHtml(s)
    }

    @Test
    fun decodesBasicEntities() {
        assertEquals("A & B", parser.decode("A &amp; B"))
        assertEquals("Don't", parser.decode("Don&#39;t"))
        assertEquals("Don't", parser.decode("Don&#039;t"))   // leading-zero form
        assertEquals("Don't", parser.decode("Don&apos;t"))
        assertEquals("say \"hi\"", parser.decode("say &quot;hi&quot;"))
        assertEquals("<tag>", parser.decode("&lt;tag&gt;"))
    }

    @Test
    fun decodesDoubleEncodedEntities() {
        // Double-encoded: one pass leaves it encoded; the loop fully decodes.
        assertEquals("A & B", parser.decode("A &amp;amp; B"))
        assertEquals("<tag>", parser.decode("&amp;lt;tag&amp;gt;"))
        assertEquals("Don't", parser.decode("Don&amp;#39;t"))
    }

    @Test
    fun decodesTripleEncodedEntities() {
        assertEquals("A & B", parser.decode("A &amp;amp;amp; B"))
    }

    @Test
    fun leavesPlainTextUntouched() {
        assertEquals("Midnight Rain", parser.decode("Midnight Rain"))
        assertEquals("", parser.decode(""))
        assertEquals("100% & more", parser.decode("100% & more"))
    }

    @Test
    fun handlesMixedEncodedAndPlain() {
        assertEquals("A & B < C", parser.decode("A &amp;amp; B &lt; C"))
    }
}
