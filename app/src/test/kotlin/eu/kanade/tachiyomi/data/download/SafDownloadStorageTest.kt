package eu.kanade.tachiyomi.data.download

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import eu.kanade.tachiyomi.core.download.DownloadPath
import eu.kanade.tachiyomi.core.download.child
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver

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

        SafDownloadStorage(resolver = application.contentResolver, tree = provider.treeUri())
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
    fun `a folder on a card that was taken out is not reachable`() {
        assertTrue(storage.isReachable())

        provider.isRemoved = true

        assertFalse(storage.isReachable())
    }

    private companion object {
        const val AUTHORITY = "eu.kanade.tachiyomi.test.saf"
        const val PIECES = 5_000
    }
}
