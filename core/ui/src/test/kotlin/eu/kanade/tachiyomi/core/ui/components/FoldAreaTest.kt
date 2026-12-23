package eu.kanade.tachiyomi.core.ui.components

import android.graphics.Rect
import androidx.window.layout.FoldingFeature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FoldAreaTest {
    @Test
    fun `a separating vertical fold takes its width from the window`() {
        val hinge = FakeFold(bounds = Rect(1000, 0, 1080, 1800))

        assertEquals(FoldArea(left = 1000, right = 1080), listOf(hinge).foldArea())
    }

    @Test
    fun `a flat fold takes nothing`() {
        val flat = FakeFold(bounds = Rect(1040, 0, 1040, 1800), isSeparating = false)

        assertNull(listOf(flat).foldArea())
    }

    @Test
    fun `a horizontal fold takes nothing`() {
        val tabletop =
            FakeFold(bounds = Rect(0, 900, 2000, 900), orientation = FoldingFeature.Orientation.HORIZONTAL)

        assertNull(listOf(tabletop).foldArea())
    }

    private class FakeFold(
        override val bounds: Rect,
        override val isSeparating: Boolean = true,
        override val orientation: FoldingFeature.Orientation = FoldingFeature.Orientation.VERTICAL,
    ) : FoldingFeature {
        override val occlusionType = FoldingFeature.OcclusionType.NONE
        override val state = FoldingFeature.State.HALF_OPENED
    }
}
