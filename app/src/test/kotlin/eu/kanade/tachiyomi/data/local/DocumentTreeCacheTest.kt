package eu.kanade.tachiyomi.data.local

import android.app.Application
import androidx.core.net.toUri
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DocumentTreeCacheTest {
    private val cache = DocumentTreeCache(RuntimeEnvironment.getApplication() as Application)

    private val uri = "content://provider/tree/a/document/a%2Fch.cbz".toUri()

    private var opened = 0

    private fun entry(
        size: Long,
        lastModified: Long = 1L,
    ) = DocumentEntry(
        documentId = "a/ch.cbz",
        name = "ch.cbz",
        mimeType = "application/zip",
        lastModified = lastModified,
        size = size,
    )

    private fun copy(
        bytes: ByteArray,
        lastModified: Long = 1L,
    ) = cache.copy(uri = uri, entry = entry(bytes.size.toLong(), lastModified)) {
        opened++
        bytes.inputStream()
    }

    @Test
    fun `a document is copied once while its size and date stay the same`() {
        val first = copy(byteArrayOf(1, 2, 3))
        val second = copy(byteArrayOf(1, 2, 3))

        assertEquals(first, second)
        assertEquals(1, opened)
        assertArrayEquals(byteArrayOf(1, 2, 3), second?.readBytes())
    }

    @Test
    fun `an edited document gets a new copy`() {
        val first = copy(byteArrayOf(1, 2, 3))
        val edited = copy(byteArrayOf(1, 2, 3), lastModified = 2L)

        assertNotEquals(first, edited)
        assertEquals(2, opened)
    }

    @Test
    fun `a document that cannot be opened has no copy`() {
        assertNull(cache.copy(uri = uri, entry = entry(size = 3)) { null })
    }
}
