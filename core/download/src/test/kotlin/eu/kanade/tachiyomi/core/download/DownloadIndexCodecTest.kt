package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadIndexCodecTest {
    @Test
    fun `round trips works with unicode and special characters`() {
        val snapshot =
            mapOf(
                DownloadWorkKey(sourceId = 1L, workPath = "/obra/日本語") to setOf("capítulo 1", "cap:2"),
                DownloadWorkKey(sourceId = 2L, workPath = "../b") to setOf("plain"),
            )

        val encoded = DownloadIndexCodec.encode(snapshot)
        val decoded = DownloadIndexCodec.decode(encoded)

        assertEquals(snapshot, decoded)
        assertTrue(encoded.endsWith("\n"))
        assertEquals("tachi-download-index 1", encoded.lines().first())
    }

    @Test
    fun `encoding is deterministic`() {
        val first =
            mapOf(
                DownloadWorkKey(sourceId = 2L, workPath = "/b") to setOf("z", "a"),
                DownloadWorkKey(sourceId = 1L, workPath = "/a") to setOf("m"),
            )
        val second =
            mapOf(
                DownloadWorkKey(sourceId = 1L, workPath = "/a") to setOf("m"),
                DownloadWorkKey(sourceId = 2L, workPath = "/b") to setOf("a", "z"),
            )

        assertEquals(DownloadIndexCodec.encode(first), DownloadIndexCodec.encode(second))
    }

    @Test
    fun `decodes empty valid payload and rejects wrong header`() {
        val empty = DownloadIndexCodec.encode(emptyMap())

        assertTrue(DownloadIndexCodec.decode(empty).isEmpty())
        val wrongHeader = "other header" + '\t' + "1" + '\t' + "d29ya1" + '\t' + "Y2g="

        assertTrue(DownloadIndexCodec.decode(wrongHeader).isEmpty())
        assertTrue(DownloadIndexCodec.decode("").isEmpty())
    }

    @Test
    fun `skips malformed lines and keeps valid ones`() {
        val valid =
            DownloadIndexCodec.encode(
                mapOf(DownloadWorkKey(sourceId = 5L, workPath = "/ok") to setOf("name")),
            )
        val tab = '\t'
        val corrupted =
            valid +
                "bad line" + '\n' +
                "notanumber" + tab + "YQ" + tab + "Yg" + '\n' +
                "7" + tab + "%%%" + tab + "Yg" + '\n' +
                "8" + tab + "YQ" + '\n'

        val decoded = DownloadIndexCodec.decode(corrupted)

        assertEquals(
            mapOf(DownloadWorkKey(sourceId = 5L, workPath = "/ok") to setOf("name")),
            decoded,
        )
    }
}
