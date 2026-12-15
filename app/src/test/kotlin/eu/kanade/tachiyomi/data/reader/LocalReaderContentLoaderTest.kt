package eu.kanade.tachiyomi.data.reader

import android.app.Application
import android.graphics.Bitmap
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class LocalReaderContentLoaderTest {
    @Test
    fun `remote sources are rejected instead of opening local files`() =
        runTest {
            val loader =
                LocalReaderContentLoader(
                    application = RuntimeEnvironment.getApplication() as Application,
                    ioDispatcher = StandardTestDispatcher(testScheduler),
                )
            val key = WorkKey(sourceId = 1L, path = "work")
            val expected = ChapterContentResult.Failed(ChapterContentFailure.UNSUPPORTED_SOURCE)

            assertEquals(expected, loader.mangaPageNames(key = key, chapterPath = "work/chapter"))
            assertEquals(expected, loader.novelText(key = key, chapterPath = "work/chapter"))
        }

    @Test
    fun `local pages can be listed and decoded one at a time`() =
        runTest {
            val application = RuntimeEnvironment.getApplication() as Application
            val root = checkNotNull(application.getExternalFilesDir(null)).resolve("local")
            val chapter = root.resolve("reader-test/chapter")
            val imageFile = chapter.resolve("page.png")
            val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
            val loader: ReaderContentLoader =
                LocalReaderContentLoader(application, StandardTestDispatcher(testScheduler))
            val key = WorkKey(sourceId = 0L, path = "reader-test")

            check(chapter.mkdirs())

            try {
                imageFile.outputStream().use { stream ->
                    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
                }

                val names = loader.mangaPageNames(key = key, chapterPath = "reader-test/chapter")
                val page = loader.mangaPage(key = key, chapterPath = "reader-test/chapter", name = "page.png")
                val absent = loader.mangaPage(key = key, chapterPath = "reader-test/chapter", name = "absent.png")

                assertEquals(ChapterContentResult.Ready(listOf("page.png")), names)
                assertTrue(page is ChapterContentResult.Ready)
                assertEquals(ChapterContentResult.Failed(ChapterContentFailure.FILE_NOT_FOUND), absent)
            } finally {
                bitmap.recycle()
                imageFile.delete()
                chapter.delete()
                chapter.parentFile?.delete()
            }
        }
}
