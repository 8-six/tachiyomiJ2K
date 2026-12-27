package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TachiStepperRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var value by mutableIntStateOf(0)

    private val row
        get() = composeRule.onNodeWithText("Height")

    private val less
        get() = composeRule.onNodeWithContentDescription("Decrease: Height")

    private val more
        get() = composeRule.onNodeWithContentDescription("Increase: Height")

    @Test
    fun `a tap moves one step and the ends of the range stop it`() {
        show(start = 65)
        less.performClick()

        assertEquals(60, value)

        less.assertIsNotEnabled()
        repeat(9) { if (value < 100) more.performClick() }

        assertEquals(100, value)

        more.assertIsNotEnabled()
        less.assertIsEnabled()
    }

    @Test
    fun `a value between two stops goes to the nearest one on the side of the button`() {
        show(start = 72)
        more.performClick()

        assertEquals(75, value)

        composeRule.runOnIdle { value = 72 }
        less.performClick()

        assertEquals(70, value)
    }

    @Test
    fun `a button held down goes on until it is let go`() {
        show(start = 0, range = 0..1000, step = 1)
        composeRule.mainClock.autoAdvance = false
        more.performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(HOLD_MILLIS)

        val held = value

        assertTrue("$held", held > 5)

        more.performTouchInput { up() }
        composeRule.mainClock.advanceTimeBy(HOLD_MILLIS)

        assertEquals(held, value)

        composeRule.mainClock.autoAdvance = true
        more.performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(held + 1, value)
    }

    @Test
    fun `a hold that reaches the end leaves the other button working`() {
        show(start = 90)
        composeRule.mainClock.autoAdvance = false
        more.performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(HOLD_MILLIS)

        assertEquals(100, value)

        more.performTouchInput { up() }
        composeRule.mainClock.autoAdvance = true
        less.performClick()

        assertEquals(95, value)
    }

    @Test
    fun `a screen reader hears the value and sets it on the row`() {
        show(start = 60)
        row
            .assert(hasStateDescription("60%"))
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo(current = 60f, range = 60f..100f, steps = 7),
                ),
            )
        row.performSemanticsAction(SemanticsActions.SetProgress) { setProgress -> check(setProgress(78f)) }

        assertEquals(80, value)

        more.assert(hasStateDescription("80%")).assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
    }

    private fun show(
        start: Int,
        range: IntRange = 60..100,
        step: Int = 5,
    ) {
        value = start
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TachiStepperRow(
                    label = "Height",
                    value = value,
                    range = range,
                    valueText = "$value%",
                    onValueChange = { changed -> value = changed },
                    step = step,
                )
            }
        }
    }

    private companion object {
        const val HOLD_MILLIS = 1500L
    }
}
