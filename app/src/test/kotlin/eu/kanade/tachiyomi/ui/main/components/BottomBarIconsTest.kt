package eu.kanade.tachiyomi.ui.main.components

import android.content.Context
import androidx.core.graphics.drawable.toBitmap
import androidx.test.core.app.ApplicationProvider
import eu.kanade.tachiyomi.R
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi")
class BottomBarIconsTest {
    @Test
    fun `the extensions icons start on the still image of their tab`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val ends =
            mapOf(
                R.drawable.anim_extensions_outline_to_filled to R.drawable.ic_extensions_filled_24dp,
                R.drawable.anim_extensions_filled_to_outline to R.drawable.ic_extensions_outline_24dp,
            )

        ends.forEach { (animated, still) ->
            val name = context.resources.getResourceEntryName(animated)
            val start =
                ends.getValue(ends.keys.first { it != animated && context.tabOf(it) == context.tabOf(animated) })

            // The first frame is what the tab showed before, or the icon would jump as it starts.
            val gap = context.drawn(animated).zip(context.drawn(start)).count { (one, other) -> one != other }

            assertTrue("$name starts $gap pixels away from its still image", gap < MAX_GAP)
            assertNotEquals(name, context.drawn(start), context.drawn(still))
        }
    }

    private fun Context.tabOf(drawable: Int): String = resources.getResourceEntryName(drawable).split("_")[1]

    private fun Context.drawn(drawable: Int): List<Boolean> {
        val bitmap = checkNotNull(getDrawable(drawable)).toBitmap(width = ICON_PIXELS, height = ICON_PIXELS)
        val pixels = IntArray(ICON_PIXELS * ICON_PIXELS)

        bitmap.getPixels(pixels, 0, ICON_PIXELS, 0, 0, ICON_PIXELS, ICON_PIXELS)

        return pixels.map { pixel -> pixel ushr 24 > HALF }
    }

    private companion object {
        const val ICON_PIXELS = 96
        const val HALF = 127

        // Smoothed edges differ by a few pixels.
        const val MAX_GAP = 40
    }
}
