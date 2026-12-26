package eu.kanade.tachiyomi.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PageMotionTest {
    @Test
    fun `an entering page ends at rest, however it comes`() {
        (PageMotionKind.entries - PageMotionKind.PREDICTIVE).forEach { kind ->
            assertEquals(PageFrame(), pageFrame(kind = kind, isEntering = true, fraction = 1f))
        }
    }

    @Test
    fun `the page that leaves is gone before the next one shows`() {
        listOf(PageMotionKind.PUSH, PageMotionKind.POP, PageMotionKind.TAB).forEach { kind ->
            (0..100).forEach { step ->
                val fraction = step / 100f
                val leaving = pageFrame(kind = kind, isEntering = false, fraction = fraction).alpha
                val entering = pageFrame(kind = kind, isEntering = true, fraction = fraction).alpha

                assertTrue("$kind at $fraction", leaving == 0f || entering == 0f)
            }
        }
    }

    @Test
    fun `a push and a pop travel 30 dp in opposite directions`() {
        assertEquals(30f, pageFrame(PageMotionKind.PUSH, isEntering = true, fraction = 0f).translationDp, 0.01f)
        assertEquals(-30f, pageFrame(PageMotionKind.POP, isEntering = true, fraction = 0f).translationDp, 0.01f)
    }

    @Test
    fun `the page under a back gesture follows the top one, which fades as it slides`() {
        val top = pageFrame(PageMotionKind.PREDICTIVE, isEntering = false, fraction = 0.5f)
        val under = pageFrame(PageMotionKind.PREDICTIVE, isEntering = true, fraction = 0.5f)

        assertEquals(0.565f, top.alpha, 0.01f)
        assertEquals(0.065f, top.translationWidths, 0.001f)
        assertEquals(1f - top.alpha, under.alpha, 0.001f)
        assertEquals(top.translationWidths - 0.2f, under.translationWidths, 0.001f)
    }

    @Test
    fun `a released gesture goes on from where the finger left it, and ends`() {
        listOf(true, false).forEach { isEntering ->
            val held = pageFrame(PageMotionKind.PREDICTIVE, isEntering = isEntering, fraction = 0.4f)

            val released = release(isEntering = isEntering, fraction = 0.4f)

            assertEquals(held.alpha, released.alpha, 0.001f)
            assertEquals(held.translationWidths, released.translationWidths, 0.001f)
            assertEquals(held.shadow, released.shadow, 0.001f)
        }

        assertEquals(PageFrame(), release(isEntering = true, fraction = 1f))
        assertEquals(0f, release(isEntering = false, fraction = 1f).alpha, 0f)
        assertEquals(30f, release(isEntering = false, fraction = 1f).translationDp, 0f)
    }

    private fun release(
        isEntering: Boolean,
        fraction: Float,
    ): PageFrame =
        pageFrame(
            kind = PageMotionKind.PREDICTIVE,
            isEntering = isEntering,
            fraction = fraction,
            releasedAt = 0.4f,
        )
}
