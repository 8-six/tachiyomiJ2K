package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val PAGE = "page"
private const val STEPS = 50

@RunWith(RobolectricTestRunner::class)
class HorizontalSwipeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val scroll = ScrollState(initial = 0)
    private val pageSwipes = mutableListOf<Int>()
    private val rowSwipes = mutableListOf<TachiSwipeDirection>()

    @Test
    fun `a level swipe leaves the page, either way`() {
        showPage()

        drag(Offset(x = -150f, y = 10f))
        drag(Offset(x = 150f, y = -10f))

        assertEquals(listOf(-1, 1), pageSwipes)
    }

    @Test
    fun `a slanted drag scrolls and stays on the page`() {
        showPage()

        drag(Offset(x = -140f, y = -90f))

        assertEquals(emptyList<Int>(), pageSwipes)
        assertTrue(scroll.value > 0)
    }

    // The arc of a thumb: it leaves sideways and then goes up.
    @Test
    fun `a swipe that turns into a scroll stays on the page`() {
        showPage()

        drag(first = Offset(x = -40f, y = 0f), second = Offset(x = -70f, y = -150f))

        assertEquals(emptyList<Int>(), pageSwipes)
    }

    @Test
    fun `a short swipe or one that is taken back stays on the page`() {
        showPage()

        drag(Offset(x = -70f, y = 0f))
        drag(first = Offset(x = -200f, y = 0f), second = Offset(x = 100f, y = 0f))

        assertEquals(emptyList<Int>(), pageSwipes)
    }

    @Test
    fun `a slanted drag over a row scrolls and a level one swipes it`() {
        showRows()

        drag(Offset(x = 140f, y = -90f))
        assertEquals(emptyList<TachiSwipeDirection>(), rowSwipes)
        assertTrue(scroll.value > 0)

        drag(Offset(x = 140f, y = 10f))
        assertEquals(listOf(TachiSwipeDirection.START_TO_END), rowSwipes)
    }

    // Each move, in dp, goes in even steps, and the finger lifts at the end.
    private fun drag(
        first: Offset,
        second: Offset? = null,
    ) {
        composeRule.onNodeWithTag(PAGE).performTouchInput {
            down(center)

            for (move in listOfNotNull(first, second)) {
                repeat(STEPS) { moveBy(move * density / STEPS.toFloat()) }
            }

            up()
        }

        composeRule.waitForIdle()
    }

    private fun showPage() {
        composeRule.setContent {
            Box(
                Modifier
                    .size(300.dp)
                    .testTag(PAGE)
                    .horizontalSwipe(distance = TachiPageSwipeDistance) { step -> pageSwipes += step },
            ) {
                Box(Modifier.verticalScroll(scroll)) { Box(Modifier.fillMaxWidth().height(2_000.dp)) }
            }
        }
    }

    private fun showRows() {
        composeRule.setContent {
            Column(Modifier.size(300.dp).testTag(PAGE).verticalScroll(scroll)) {
                repeat(20) {
                    TachiSwipeRow(
                        onSwipe = { direction -> rowSwipes += direction },
                        background = { _, _ -> },
                        isSpringingBack = true,
                    ) { Box(Modifier.fillMaxWidth().height(100.dp)) }
                }
            }
        }
    }
}
