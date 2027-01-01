package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val RowHeight = 50.dp

@RunWith(RobolectricTestRunner::class)
class LazyReorderTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val rows = mutableStateListOf<Int>().apply { addAll(0 until 20) }
    private val listState = LazyListState()
    private val ends = mutableListOf<Boolean>()

    private fun show() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                val reorder = rememberLazyReorder(listState) { key -> key is Int }

                LazyColumn(state = listState, modifier = Modifier.height(RowHeight * 8)) {
                    items(rows, key = { row -> row }) { row ->
                        val place =
                            if (reorder.draggedKey == row) {
                                Modifier.lazyDraggedRow(reorder = reorder, card = RectangleShape)
                            } else {
                                tachiRowMotion()
                            }

                        val handle =
                            Modifier.lazyReorderHandle(
                                key = row,
                                reorder = reorder,
                                onMove = ::trade,
                                onEnd = { isDropped -> ends += isDropped },
                            )

                        Box(
                            modifier =
                                place
                                    .then(handle)
                                    .fillMaxWidth()
                                    .height(RowHeight)
                                    .testTag("$row"),
                        )
                    }

                    item(key = "footer") { Box(modifier = Modifier.height(RowHeight)) }
                }
            }
        }
    }

    private fun trade(
        from: Any,
        to: Any,
    ) {
        rows.add(index = rows.indexOf(to), element = rows.removeAt(rows.indexOf(from)))
    }

    private fun row(row: Int): SemanticsNodeInteraction = composeRule.onNodeWithTag("$row")

    private fun topOf(row: Int): Float = row(row).getUnclippedBoundsInRoot().top.value

    @Test
    fun `a flick drops the row where the finger left it`() {
        show()

        // Every move comes before the list could lay out the first trade, and the finger lifts on the last one.
        row(1).performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(x = 0f, y = height / 2f), delayMillis = 1) }
            up()
        }

        composeRule.waitForIdle()

        assertEquals(listOf(0, 2, 3, 4, 5, 6, 1, 7), rows.take(8))
        assertEquals(listOf(true), ends)
    }

    @Test
    fun `a flick past the last row on screen goes as far as the rows do`() {
        show()
        row(6).performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(x = 0f, y = -height.toFloat()), delayMillis = 1) }
            up()
        }

        composeRule.waitForIdle()

        assertEquals(listOf(6, 0, 1, 2), rows.take(4))
        assertEquals(0, listState.firstVisibleItemIndex)
    }

    @Test
    fun `a row held at the edge scrolls the list until the rows end`() {
        show()
        row(1).performTouchInput {
            down(center)
            moveBy(Offset(x = 0f, y = height * 6f))
        }

        composeRule.mainClock.advanceTimeBy(500)
        assertTrue(listState.firstVisibleItemIndex > 0)
        composeRule.mainClock.advanceTimeBy(5_000)
        row(1).performTouchInput { up() }
        composeRule.waitForIdle()

        assertEquals(1, rows.last())
        assertEquals(listOf(true), ends)
    }

    @Test
    fun `a dropped row moves to its place and does not jump there`() {
        show()
        composeRule.mainClock.autoAdvance = false
        row(1).performTouchInput {
            down(center)
            moveBy(Offset(x = 0f, y = height * 2.4f + viewConfiguration.touchSlop))
        }

        composeRule.mainClock.advanceTimeBy(100)

        val dropped = topOf(1)

        row(1).performTouchInput { up() }

        val tops =
            List(40) {
                composeRule.mainClock.advanceTimeByFrame()
                topOf(1)
            }

        assertEquals(RowHeight.value * 3.4f, dropped, 1f)
        assertEquals(RowHeight.value * 3, tops.last(), 0.5f)
        assertTrue("$tops", (listOf(dropped) + tops).zipWithNext().all { (from, to) -> from - to in -0.1f..8f })
    }

    @Test
    fun `a cancelled drag says so`() {
        show()
        row(1).performTouchInput {
            down(center)
            moveBy(Offset(x = 0f, y = height.toFloat()))
            cancel()
        }

        composeRule.waitForIdle()

        assertEquals(listOf(false), ends)
    }
}
