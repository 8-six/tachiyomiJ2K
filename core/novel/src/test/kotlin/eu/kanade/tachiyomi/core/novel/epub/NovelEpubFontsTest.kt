package eu.kanade.tachiyomi.core.novel.epub

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.security.MessageDigest

class NovelEpubFontsTest {
    private val original = ByteArray(2048) { (it % 251).toByte() }

    @Test
    fun `idpf round trip changes only the first 1040 bytes`() {
        val identifier = "urn:uuid:1234-5678"
        val algorithm = "http://www.idpf.org/2008/embedding"
        val once = NovelEpubFonts.deobfuscate(original, algorithm, identifier)

        assertFalse(
            once
                .copyOfRange(fromIndex = 0, toIndex = 1040)
                .contentEquals(original.copyOfRange(fromIndex = 0, toIndex = 1040)),
        )
        assertArrayEquals(
            original.copyOfRange(fromIndex = 1040, toIndex = original.size),
            once.copyOfRange(fromIndex = 1040, toIndex = once.size),
        )
        assertArrayEquals(original, NovelEpubFonts.deobfuscate(once, algorithm, identifier))
    }

    @Test
    fun `idpf key is the sha1 of the identifier without whitespace`() {
        val algorithm = "http://www.idpf.org/2008/embedding"
        val key = MessageDigest.getInstance("SHA-1").digest("urn:uuid:1234".toByteArray(Charsets.UTF_8))
        val expected =
            ByteArray(original.size) { index ->
                if (index <
                    1040
                ) {
                    (original[index].toInt() xor key[index % key.size].toInt()).toByte()
                } else {
                    original[index]
                }
            }

        assertArrayEquals(expected, NovelEpubFonts.deobfuscate(original, algorithm, " urn:uuid:1234 "))
        assertArrayEquals(
            NovelEpubFonts.deobfuscate(original, algorithm, "urn:uuid:1234"),
            NovelEpubFonts.deobfuscate(original, algorithm, "\turn:uuid:1234\r\n"),
        )
    }

    @Test
    fun `adobe xors the first 1024 bytes with the uuid bytes`() {
        val algorithm = "http://ns.adobe.com/pdf/enc#RC"
        val identifier = "urn:uuid:00112233-4455-6677-8899-aabbccddeeff"
        val key =
            listOf(0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77, 0x88, 0x99, 0xAA, 0xBB, 0xCC, 0xDD, 0xEE, 0xFF)
                .map { it.toByte() }
                .toByteArray()
        val expected =
            ByteArray(original.size) { index ->
                if (index <
                    1024
                ) {
                    (original[index].toInt() xor key[index % key.size].toInt()).toByte()
                } else {
                    original[index]
                }
            }

        val once = NovelEpubFonts.deobfuscate(original, algorithm, identifier)

        assertArrayEquals(expected, once)
        assertArrayEquals(original, NovelEpubFonts.deobfuscate(once, algorithm, identifier))
    }

    @Test
    fun `unknown algorithm and short files`() {
        assertArrayEquals(
            original,
            NovelEpubFonts.deobfuscate(
                bytes = original,
                algorithm = "https://example.com/other",
                uniqueIdentifier = "urn:uuid:1234",
            ),
        )
        assertArrayEquals(
            original,
            NovelEpubFonts.deobfuscate(bytes = original, algorithm = "", uniqueIdentifier = "urn:uuid:1234"),
        )
        val short = byteArrayOf(1, 2, 3, 4, 5)
        val once =
            NovelEpubFonts.deobfuscate(
                bytes = short,
                algorithm = "http://www.idpf.org/2008/embedding",
                uniqueIdentifier = "urn:uuid:1234",
            )

        assertArrayEquals(
            short,
            NovelEpubFonts.deobfuscate(
                bytes = once,
                algorithm = "http://www.idpf.org/2008/embedding",
                uniqueIdentifier = "urn:uuid:1234",
            ),
        )
        assertTrue(once.size == short.size)
    }
}
