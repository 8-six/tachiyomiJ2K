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

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ImageFilesTest {
    private fun isImage(
        name: String,
        bytes: ByteArray = ByteArray(0),
    ) = ImageFiles.isImage(name) { bytes.inputStream() }

    @Test
    fun `a known extension is an image whatever the content`() {
        assertTrue(isImage("001.JPG"))
        assertTrue(isImage("a/b.webp"))
    }

    @Test
    fun `a file without a usable extension is found by its first bytes`() {
        assertTrue(isImage("page", PNG_BYTES))
        assertTrue(isImage("page.bin", byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())))
        assertTrue(isImage("page", "GIF89a".toByteArray()))
        assertTrue(isImage("page", "RIFF0000WEBPVP8 ".toByteArray()))
        assertTrue(isImage("page", "0000ftypavif0000".toByteArray()))
    }

    @Test
    fun `other files are not images`() {
        assertFalse(isImage("ComicInfo.xml", "<ComicInfo/>".toByteArray()))
        assertFalse(isImage("notes", "hello world".toByteArray()))
        assertFalse(isImage("video", "0000ftypmp420000".toByteArray()))
    }
}
