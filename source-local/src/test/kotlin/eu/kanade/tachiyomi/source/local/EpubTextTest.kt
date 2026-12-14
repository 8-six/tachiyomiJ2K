@file:Suppress(
    "BooleanPropertyNaming",
    "CascadingCallWrapping",
    "LongParameterList",
    "MissingUseCall",
    "NamedArguments",
    "ReplaceSafeCallChainWithRun",
    "StringShouldBeRawString",
    "TrimMultilineRawString",
    "UnnamedParameterUse",
    "UseDataClass",
    "MaxLineLength",
) // Fixtures favor short positional calls and literal archive text over detekt style rules; streams are test-local.

package eu.kanade.tachiyomi.source.local

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.charset.Charset

class EpubTextTest {
    @Test
    fun `links resolve against the folder of the file`() {
        assertEquals("OEBPS/images/a.png", resolveArchivePath("OEBPS/s1.xhtml", "images/a.png"))
        assertEquals("OEBPS/a.png", resolveArchivePath("OEBPS/text/s1.xhtml", "../a.png"))
        assertEquals("images/a.png", resolveArchivePath("OEBPS/s1.xhtml", "/images/a.png"))
    }

    @Test
    fun `parent segments stop at the archive root`() {
        assertEquals("etc/passwd", resolveArchivePath("OEBPS/s1.xhtml", "../../../../etc/passwd"))
    }

    @Test
    fun `a fragment is dropped and an empty target is the base`() {
        assertEquals("OEBPS/s2.xhtml", resolveArchivePath("OEBPS/s1.xhtml", "s2.xhtml#top"))
        assertEquals("OEBPS/s1.xhtml", resolveArchivePath("OEBPS/s1.xhtml", "#top"))
    }

    @Test
    fun `percent sequences decode as UTF-8 and plus stays`() {
        assertEquals("a b+c é", percentDecode("a%20b+c%20%C3%A9"))
        assertEquals("100%", percentDecode("100%"))
        assertEquals("%zz", percentDecode("%zz"))
        assertEquals("a%-1", percentDecode("a%-1"))
        assertEquals("a%+f", percentDecode("a%+f"))
    }

    @Test
    fun `the charset comes from the bom or the declaration`() {
        assertEquals(Charsets.UTF_16LE, charsetOf(byteArrayOf(0xFF.toByte(), 0xFE.toByte(), 0x41, 0)))
        assertEquals(
            Charset.forName("ISO-8859-1"),
            charsetOf("<?xml version=\"1.0\" encoding=\"ISO-8859-1\"?>".toByteArray()),
        )
        assertEquals(Charset.forName("windows-1252"), charsetOf("<meta charset=windows-1252>".toByteArray()))
        assertEquals(Charsets.UTF_8, charsetOf("<?xml encoding=\"nonsense-x\"?>".toByteArray()))
        assertEquals(Charsets.UTF_8, charsetOf(ByteArray(0)))
    }
}
