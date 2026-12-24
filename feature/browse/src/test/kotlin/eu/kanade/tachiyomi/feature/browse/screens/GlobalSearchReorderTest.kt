package eu.kanade.tachiyomi.feature.browse.screens

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.browse.components.globalSearchRowTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val FRAMES = 12

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1200dp-mdpi")
class GlobalSearchReorderTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val rows = GlobalSearchContentTest.RESULTS.rows
    private var state by mutableStateOf(GlobalSearchContentTest.RESULTS)

    @Test
    fun `rows that change places never cross each other and the list stays at its top`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                GlobalSearchContent(state = state, onEvent = {}, onBack = {}, onSourceClick = { _, _ -> })
            }
        }

        composeRule.waitForIdle()
        val top = rowTop(rows.first().source.id)
        val before = screen()

        composeRule.mainClock.autoAdvance = false

        state = GlobalSearchContentTest.RESULTS.copy(rows = rows.reversed())
        val frames =
            List(FRAMES) {
                composeRule.mainClock.advanceTimeByFrame()
                screen()
            }

        composeRule.mainClock.advanceTimeBy(2_000L)
        val settled = screen()

        assertFalse(before.sameAs(settled))
        assertEquals(
            emptyList<Int>(),
            frames.indices.filterNot { index -> frames[index].sameAs(before) || frames[index].sameAs(settled) },
        )
        assertEquals(top, rowTop(rows.last().source.id))
    }

    private fun rowTop(sourceId: Long): Float {
        val node = composeRule.onNodeWithTag(globalSearchRowTag(sourceId)).fetchSemanticsNode()

        return node.positionInRoot.y
    }

    private fun screen(): Bitmap {
        val node = composeRule.onNodeWithTag(GLOBAL_SEARCH_LIST_TAG)

        return node.captureToImage().asAndroidBitmap()
    }
}
