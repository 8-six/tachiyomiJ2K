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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.IOException
import java.io.OutputStream

class BoundedInputStreamTest {
    @Test
    fun `reads up to the limit`() {
        val stream = BoundedInputStream(ByteArray(10).inputStream(), 10)

        assertEquals(10, stream.readBytes().size)
    }

    @Test
    fun `fails after the limit`() {
        val stream = BoundedInputStream(ByteArray(11).inputStream(), 10)

        assertThrows<IOException> { stream.transferTo(OutputStream.nullOutputStream()) }
    }

    @Test
    fun `single byte reads count too`() {
        val stream = BoundedInputStream(ByteArray(3).inputStream(), 2)

        stream.read()
        stream.read()

        assertThrows<IOException> { stream.read() }
    }

    @Test
    fun `readAtMost returns null when the stream is larger`() {
        assertNull(ByteArray(5).inputStream().readAtMost(4))
        assertEquals(4, ByteArray(4).inputStream().readAtMost(4)?.size)
    }
}
