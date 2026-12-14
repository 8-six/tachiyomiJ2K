@file:Suppress("MissingUseCall") // The test reads the response body streams directly, without an HTTP call.

package eu.kanade.tachiyomi.network

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ProgressResponseBodyTest {
    @Test
    fun `progress is reported while the body is read to the end`() {
        val updates = mutableListOf<Triple<Long, Long, Boolean>>()
        val listener =
            object : ProgressListener {
                override fun update(
                    bytesRead: Long,
                    contentLength: Long,
                    done: Boolean,
                ) {
                    updates += Triple(first = bytesRead, second = contentLength, third = done)
                }
            }

        val original = "hello".toResponseBody("text/plain".toMediaType())
        val body =
            ProgressResponseBody(
                responseBody = original,
                progressListener = listener,
            )

        val text = body.source().readUtf8()

        body.source().exhausted()

        assertEquals("hello", text)
        assertEquals(original.contentType(), body.contentType())
        assertEquals(5L, body.contentLength())
        assertTrue(updates.isNotEmpty())
        assertEquals(Triple(first = 5L, second = 5L, third = true), updates.last())
    }
}
