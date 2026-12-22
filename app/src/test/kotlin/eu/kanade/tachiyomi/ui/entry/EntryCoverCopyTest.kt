package eu.kanade.tachiyomi.ui.entry

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_COVER_TAG
import eu.kanade.tachiyomi.feature.manga.screens.EntryActions
import eu.kanade.tachiyomi.feature.manga.screens.EntryContent
import eu.kanade.tachiyomi.feature.manga.state.EntryCover
import eu.kanade.tachiyomi.feature.manga.state.EntryHeader
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.nio.ByteBuffer

/** Copying needs the app's own FileProvider, so the details' cover is copied here and not in its module. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, qualifiers = "w452dp-h985dp-450dpi")
class EntryCoverCopyTest {
    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `a copied cover is a picture other apps can read`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        val picture = folder.newFile("cover.png")

        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)

        // Robolectric looks up the buffer classes on their first native use, and aborts the JVM when that happens on
        // one of Coil's threads. This makes it happen here.
        bitmap.copyPixelsToBuffer(ByteBuffer.allocate(bitmap.byteCount))
        picture.outputStream().use { output -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, output) }


        val cover = EntryCover(key = WorkKey(sourceId = 1L, path = "/blue"), url = "file://${picture.path}")

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntryContent(
                    state = EntryUiState(isLoading = false, title = "Blue Period", header = EntryHeader(cover = cover)),
                    actions = EntryActions(),
                )
            }
        }

        composeRule.onNodeWithTag(ENTRY_COVER_TAG).performTouchInput { longClick() }
        composeRule.onNodeWithText("Copy cover").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000L) { clipboard.hasPrimaryClip() }

        val uri = checkNotNull(clipboard.primaryClip).getItemAt(0).uri
        val copied = context.contentResolver.openInputStream(uri).use(BitmapFactory::decodeStream)

        assertEquals(WIDTH to HEIGHT, copied.width to copied.height)
    }

    private companion object {
        const val WIDTH = 20
        const val HEIGHT = 30
    }
}
