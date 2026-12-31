package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val ROW = "row"
private const val UNDER = "under"
private const val SLOW_MILLIS = 2_000L

@RunWith(RobolectricTestRunner::class)
class TachiSwipeRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val swipes = mutableListOf<TachiSwipeDirection>()
    private var otherSwipes = 0

    @Test
    fun `nothing is drawn under a row at rest and a short slow drag runs nothing`() {
        show()
        composeRule.onNodeWithTag(UNDER).assertDoesNotExist()

        drag(by = 40f)

        assertEquals(emptyList<TachiSwipeDirection>(), swipes)
        composeRule.onNodeWithTag(UNDER).assertDoesNotExist()
    }

    @Test
    fun `a slow drag past the threshold runs the swipe of its way and the row springs back`() {
        show()

        drag(by = 120f)
        drag(by = -120f)

        assertEquals(listOf(TachiSwipeDirection.START_TO_END, TachiSwipeDirection.END_TO_START), swipes)

        val bounds = composeRule.onNodeWithTag(ROW).getUnclippedBoundsInRoot()

        assertEquals(0.dp, bounds.left)
    }

    @Test
    fun `right to left mirrors the way`() {
        show(direction = LayoutDirection.Rtl)

        drag(by = 120f)

        assertEquals(listOf(TachiSwipeDirection.END_TO_START), swipes)
    }

    @Test
    fun `a way that is off does not move the row, and goes to the page behind`() {
        show(isStartToEndEnabled = false)

        drag(by = 200f)

        assertEquals(emptyList<TachiSwipeDirection>(), swipes)
        assertEquals(1, otherSwipes)

        drag(by = -120f)

        assertEquals(listOf(TachiSwipeDirection.END_TO_START), swipes)
        assertEquals(1, otherSwipes)
    }

    @Test
    fun `a row that does not spring back is left aside`() {
        show(isSpringingBack = false)

        drag(by = -120f)
        drag(by = 120f)

        assertEquals(listOf(TachiSwipeDirection.END_TO_START), swipes)
        composeRule.onNodeWithTag(UNDER).assertExists()
    }

    private fun drag(by: Float) {
        composeRule.onNodeWithTag(ROW).performTouchInput {
            val end = center.copy(x = center.x + by.dp.toPx())

            swipe(start = center, end = end, durationMillis = SLOW_MILLIS)
        }

        composeRule.waitForIdle()
    }

    private fun show(
        direction: LayoutDirection = LayoutDirection.Ltr,
        isStartToEndEnabled: Boolean = true,
        isSpringingBack: Boolean = true,
    ) {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                TachiSwipeRow(
                    onSwipe = { swipes += it },
                    background = { _, _ -> Box(Modifier.fillMaxSize().testTag(UNDER)) },
                    isStartToEndEnabled = isStartToEndEnabled,
                    isSpringingBack = isSpringingBack,
                    onOtherSwipe = { otherSwipes += 1 },
                ) {
                    Box(Modifier.fillMaxWidth().height(48.dp).testTag(ROW))
                }
            }
        }
    }
}
