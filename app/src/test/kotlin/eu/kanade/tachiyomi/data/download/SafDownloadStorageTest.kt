package eu.kanade.tachiyomi.data.download

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import eu.kanade.tachiyomi.core.download.DownloadPath
import eu.kanade.tachiyomi.core.download.child
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SafDownloadStorageTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val provider by lazy {
        FakeDocumentsProvider(context = application, root = folder.root, authority = AUTHORITY)
    }
    private val storage by lazy {
        ShadowContentResolver.registerProviderInternal(AUTHORITY, provider)

        SafDownloadStorage(
            resolver = application.contentResolver,
            tree = provider.treeUri(),
            freeBytesOf = { FREE_BYTES },
        )
    }

    @Test
    fun `a file is written and read a piece at a time`() {
        val title = DownloadPath(listOf("Source", "Title"))
        val path = title.child("Chapter 1.cbz")

        storage.writeStream(path) { output -> repeat(PIECES) { output.write(byteArrayOf(1, 2)) } }

        assertArrayEquals(
            ByteArray(PIECES * 2) { index -> (index % 2 + 1).toByte() },
            storage.readStream(path) { input -> input.readBytes() },
        )
        assertEquals((PIECES * 2).toLong(), storage.list(title).single().size)
        assertNull(storage.readStream(title.child("Chapter 2.cbz")) { input -> input.readBytes() })
    }

    @Test
    fun `the free space comes from the folder when its provider opens it`() {
        assertNull("a provider that opens no folder", storage.availableBytes(DownloadPath.ROOT))

        provider.openFolder = folder.newFile()

        assertEquals(FREE_BYTES, storage.availableBytes(DownloadPath(listOf("missing"))))

        provider.isRevoked = true

        assertNull("a folder without its grant", storage.availableBytes(DownloadPath.ROOT))
    }

    @Test
    fun `a folder on a card that was taken out is not reachable`() {
        assertTrue(storage.isReachable())

        provider.isRemoved = true

        assertFalse(storage.isReachable())
    }

    @Test
    fun `a folder whose grant was taken back reads as gone and refuses a write as any storage does`() {
        val chapter = DownloadPath(listOf("Source", "Title", "Chapter 1"))
        val page = chapter.child("001.jpg")

        storage.writeBytes(path = page, bytes = byteArrayOf(1))
        provider.isRevoked = true

        assertFalse(storage.isReachable())
        assertFalse(storage.exists(chapter))
        assertTrue(storage.list(chapter).isEmpty())
        assertNull(storage.readBytes(page))
        assertFalse(storage.delete(chapter))
        assertThrows(IOException::class.java) { storage.writeBytes(path = page, bytes = byteArrayOf(2)) }

        provider.isRevoked = false

        assertArrayEquals(byteArrayOf(1), storage.readBytes(page))
    }

    @Test
    fun `a page another app deleted fails as any storage does`() {
        val page = DownloadPath(listOf("Source", "Title", "Chapter 1", "001.jpg"))

        storage.writeBytes(path = page, bytes = byteArrayOf(1))
        provider.isForgetful = true

        assertThrows(IOException::class.java) { storage.readBytes(page) }
        assertThrows(IOException::class.java) { storage.readStream(page) { input -> input.readBytes() } }
    }

    private companion object {
        const val FREE_BYTES = 1_000L
        const val AUTHORITY = "eu.kanade.tachiyomi.test.saf"
        const val PIECES = 5_000
    }
}
