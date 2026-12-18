package eu.kanade.tachiyomi.ui.security

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LockGateTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var isLocked by mutableStateOf(false)

    private var unlockRequests = 0

    @Test
    fun `the lock covers the screen and an unlock returns to the same screen with its state`() {
        show()

        // Stands in for navigating somewhere: state that only survives if the content stays composed.
        composeRule.onNodeWithText("Screen 0").performClick()
        composeRule.onNodeWithText("Screen 1").assertIsDisplayed()

        isLocked = true
        composeRule.onNodeWithTag(LOCK_GATE_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Screen 1").assertDoesNotExist()

        isLocked = false
        composeRule.onNodeWithText("Screen 1").assertIsDisplayed()
        composeRule.onNodeWithTag(LOCK_GATE_TAG).assertDoesNotExist()
    }

    @Test
    fun `the unlock button asks for the prompt again`() {
        isLocked = true
        show()

        composeRule.onNodeWithText(RuntimeEnvironment.getApplication().getString(R.string.unlock)).performClick()

        assertEquals(1, unlockRequests)
    }

    private fun show() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                LockGate(isLocked = isLocked, onUnlock = { unlockRequests++ }) {
                    var screen by remember { mutableIntStateOf(0) }

                    TextButton(onClick = { screen++ }) {
                        Text(text = "Screen $screen")
                    }
                }
            }
        }
    }
}
