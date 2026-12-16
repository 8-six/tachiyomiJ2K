package eu.kanade.tachiyomi.data.download

import android.graphics.Bitmap
import eu.kanade.tachiyomi.core.download.DownloadPath
import eu.kanade.tachiyomi.core.download.DownloadStorage
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
class AndroidTallImageSplitterTest {
    private val application = RuntimeEnvironment.getApplication()
    private val root = File(application.cacheDir, "splitter-test-${System.nanoTime()}")
    private val storage = FileDownloadStorage(root)
    private val path = DownloadPath(listOf("page.png"))

    @Before
    fun setUp() {
        root.deleteRecursively()
    }

    @Test
    fun `tall page is split into jpeg parts and the original is removed`() {
        storage.writeBytes(path, pngBytes(width = 10, height = 100))
        val splitter = AndroidTallImageSplitter(storage = storage, enabled = { true }, maxPartHeightPx = 40)

        assertTrue(splitter.split(path))

        assertFalse(storage.exists(path))
        assertEquals(
            listOf("page__001.jpg", "page__002.jpg", "page__003.jpg"),
            storage.list(DownloadPath.ROOT).map { entry -> entry.name },
        )
    }

    @Test
    fun `part write failure keeps the original and removes written parts`() {
        val failures = listOf(IOException("disk full"), IllegalStateException("encoder failed"))

        failures.forEachIndexed { index, failure ->
            val failureRoot = File(application.cacheDir, "splitter-fail-$index-${System.nanoTime()}")
            val delegate = FileDownloadStorage(failureRoot)
            val failingStorage = FailingPartStorage(delegate = delegate, failOnWrite = 3, failure = failure)
            val original = pngBytes(width = 10, height = 100)
            val failingPath = DownloadPath(listOf("page$index.png"))

            failingStorage.writeBytes(failingPath, original)
            val splitter =
                AndroidTallImageSplitter(storage = failingStorage, enabled = { true }, maxPartHeightPx = 40)

            assertFalse(splitter.split(failingPath))
            assertTrue(delegate.exists(failingPath))
            assertTrue(checkNotNull(delegate.readBytes(failingPath)).contentEquals(original))
            assertEquals(
                listOf("page$index.png"),
                delegate.list(DownloadPath.ROOT).map { entry -> entry.name },
            )
            failureRoot.deleteRecursively()
        }
    }

    @Test
    fun `disabled splitter leaves the page untouched`() {
        val bytes = pngBytes(width = 10, height = 100)

        storage.writeBytes(path, bytes)
        val splitter = AndroidTallImageSplitter(storage = storage, enabled = { false }, maxPartHeightPx = 40)

        assertTrue(splitter.split(path))
        assertTrue(storage.exists(path))
        assertTrue(checkNotNull(storage.readBytes(path)).contentEquals(bytes))
    }

    @Test
    fun `short page is left untouched`() {
        storage.writeBytes(path, pngBytes(width = 10, height = 20))
        val splitter = AndroidTallImageSplitter(storage = storage, enabled = { true }, maxPartHeightPx = 40)

        assertTrue(splitter.split(path))
        assertTrue(storage.exists(path))
    }

    private class FailingPartStorage(
        private val delegate: FileDownloadStorage,
        private val failOnWrite: Int,
        private val failure: Exception,
    ) : DownloadStorage by delegate {
        private var writes = 0

        override fun writeBytes(
            path: DownloadPath,
            bytes: ByteArray,
        ) {
            writes += 1

            if (writes == failOnWrite) throw failure

            delegate.writeBytes(path, bytes)
        }
    }

    private fun pngBytes(
        width: Int,
        height: Int,
    ): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val output = ByteArrayOutputStream()

        try {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
        } finally {
            bitmap.recycle()
        }

        return output.toByteArray()
    }
}
