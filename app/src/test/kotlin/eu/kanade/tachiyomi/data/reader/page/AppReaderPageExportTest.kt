package eu.kanade.tachiyomi.data.reader.page

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.reader.manga.state.ExportedPage
import eu.kanade.tachiyomi.feature.reader.manga.state.PageImage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AppReaderPageExportTest {
    private val application: Application = RuntimeEnvironment.getApplication()

    @Test
    fun `a shared page leaves through the app's file provider from the shared_image cache folder`() =
        runTest {
            val bytes = png()
            val export = AppReaderPageExport(application, preferences(), UnconfinedTestDispatcher(testScheduler))

            val uri = Uri.parse(export.share(page(bytes)))

            assertEquals("content", uri.scheme)
            assertEquals("${application.packageName}.files", uri.authority)
            assertEquals(listOf("shared_image", "Work - Chapter 1 - 7.png"), uri.pathSegments)
            val read = application.contentResolver.openInputStream(uri)?.use { input -> input.readBytes() }

            assertArrayEquals(bytes, read)
        }

    private fun preferences(): Preferences {
        val shared = application.getSharedPreferences("page-export-${System.nanoTime()}", Context.MODE_PRIVATE)

        return Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
    }

    private fun page(bytes: ByteArray): ExportedPage =
        ExportedPage(workTitle = "Work", chapterTitle = "Chapter 1", first = PageImage(number = 7, bytes = bytes))

    private fun png(): ByteArray {
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.GREEN) }

        return ByteArrayOutputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            output.toByteArray()
        }
    }
}
