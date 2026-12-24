package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
class TabFadeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val page = MutableTransitionState(EnterExitState.Visible)
    private var fade: TabFade? = null

    private val alpha: Float
        get() = checkNotNull(fade).alpha.value

    @Test
    fun `a tab tapped back while it leaves fades up from where it was`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            val tab = rememberTransition(page, label = "page").animateTabFade(isInstant = false)

            SideEffect { fade = tab }
        }

        composeRule.mainClock.advanceTimeByFrame()

        composeRule.runOnIdle { page.targetState = EnterExitState.PostExit }
        val leaving =
            (0 until PART_WAY).map {
                composeRule.mainClock.advanceTimeByFrame()
                composeRule.runOnIdle { alpha }
            }

        val left = leaving.last()

        composeRule.runOnIdle { page.targetState = EnterExitState.Visible }
        val seen =
            (0 until FRAMES).map {
                composeRule.mainClock.advanceTimeByFrame()
                composeRule.runOnIdle { alpha }
            }

        assertTrue("$leaving", left > 0f && left < 1f)
        // The turn takes a frame to apply, so it dips a little further; it neither blanks nor jumps.
        assertTrue("$left then $seen", seen.all { value -> value > VISIBLE })
        assertTrue("$left then $seen", (listOf(left) + seen).zipWithNext().all { (a, b) -> abs(a - b) < STEP })
        assertEquals("$seen", 1f, seen.last(), 0f)
    }

    private companion object {
        const val PART_WAY = 5
        const val FRAMES = 30
        const val VISIBLE = 0.25f
        const val STEP = 0.25f
    }
}
