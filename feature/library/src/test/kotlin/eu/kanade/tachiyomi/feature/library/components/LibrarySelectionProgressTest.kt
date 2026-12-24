package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private const val MILLIS = 200
private const val FRAMES = 8

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LibrarySelectionProgressTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var isSelected by mutableStateOf(false)
    private var progress: Float? = null

    @Test
    fun `a tile carries no animation until it is picked and then runs it both ways`() {
        show()
        assertNull(progress)
        composeRule.waitForIdle()

        composeRule.mainClock.autoAdvance = false
        isSelected = true
        Snapshot.sendApplyNotifications()
        // It comes in over several frames, so some of them are part of the way.
        val frames =
            List(FRAMES) {
                composeRule.mainClock.advanceTimeByFrame()
                progress
            }

        assertTrue("$frames", frames.any { value -> value != null && value > 0f && value < 1f })
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(1f, progress)

        isSelected = false
        composeRule.waitForIdle()
        assertEquals(0f, progress)
    }

    @Test
    fun `a tile that appears already picked shows it at once`() {
        isSelected = true
        composeRule.mainClock.autoAdvance = false

        show()

        assertEquals(1f, progress)
    }

    private fun show() {
        composeRule.setContent {
            progress = selectionProgress(isSelected, tween(MILLIS))?.value
            Box(modifier = Modifier.size(1.dp))
        }
    }
}
