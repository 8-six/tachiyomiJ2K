package eu.kanade.tachiyomi.feature.reader.manga.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.v2.createComposeRule
import eu.kanade.tachiyomi.feature.reader.manga.state.ContentBounds
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PageArtTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val seen = mutableListOf<ContentBounds?>()

    @Test
    fun `a page with cropped borders is never shown with them`() {
        show(isBorderCropped = true)
        composeRule.waitUntil(timeoutMillis = 5_000) { seen.isNotEmpty() }

        assertEquals(listOf(ContentBounds(left = 20, top = 30, right = 180, bottom = 270)), seen)
    }

    @Test
    fun `a page that keeps its borders is there from the start`() {
        show(isBorderCropped = false)
        composeRule.waitForIdle()

        assertEquals(listOf<ContentBounds?>(null), seen)
    }

    // A black drawing inside white borders of 20 and 30 pixels.
    private fun show(isBorderCropped: Boolean) {
        val bitmap = Bitmap.createBitmap(200, 300, Bitmap.Config.ARGB_8888)

        val canvas = Canvas(bitmap)

        canvas.drawColor(Color.WHITE)
        canvas.drawRect(20f, 30f, 180f, 270f, Paint().apply { color = Color.BLACK })

        val image = bitmap.asImageBitmap()

        composeRule.setContent {
            val art = rememberPageArt(image = image, isBorderCropped = isBorderCropped)

            SideEffect { if (art != null) seen += art.bounds }
        }
    }
}
