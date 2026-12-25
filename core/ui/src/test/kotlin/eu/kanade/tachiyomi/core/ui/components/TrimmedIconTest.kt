package eu.kanade.tachiyomi.core.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import coil3.size.Size
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TrimmedIconTest {
    @Test
    fun `the clear margin of an icon is cut on its four sides`() =
        runTest {
            val icon = icon(left = 20f, top = 30f, right = 80f, bottom = 90f)

            val cut = TrimmedIcon.transform(input = icon, size = Size.ORIGINAL)

            assertEquals(60, cut.width)
            assertEquals(60, cut.height)
            assertEquals(Color.RED, cut.getPixel(1, 1))
            assertEquals(Color.RED, cut.getPixel(58, 58))
        }

    @Test
    fun `a wide icon keeps its shape`() =
        runTest {
            val icon = icon(left = 10f, top = 40f, right = 90f, bottom = 60f)

            val cut = TrimmedIcon.transform(input = icon, size = Size.ORIGINAL)

            assertEquals(80, cut.width)
            assertEquals(80, cut.height)
            assertEquals(Color.TRANSPARENT, cut.getPixel(40, 5))
        }

    @Test
    fun `an icon without a margin stays as it is`() =
        runTest {
            val icon = icon(left = 0f, top = 0f, right = 100f, bottom = 100f)

            assertSame(icon, TrimmedIcon.transform(input = icon, size = Size.ORIGINAL))
        }

    private fun icon(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
    ): Bitmap {
        val icon = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)

        Canvas(icon).drawRect(left, top, right, bottom, Paint().apply { color = Color.RED })

        return icon
    }
}
