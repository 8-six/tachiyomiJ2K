package eu.kanade.tachiyomi.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PageMotionTest {
    @Test
    fun `an entering page ends at rest in every kind`() {
        PageMotionKind.entries.forEach { kind ->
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
    fun `the back gesture shrinks the top page over a still one`() {
        val top = pageFrame(PageMotionKind.PREDICTIVE, isEntering = false, fraction = 0.5f)

        assertEquals(1f, top.alpha, 0.01f)
        assertEquals(0.95f, top.scale, 0.01f)
        assertEquals(PageFrame(), pageFrame(PageMotionKind.PREDICTIVE, isEntering = true, fraction = 0.5f))
    }
}
