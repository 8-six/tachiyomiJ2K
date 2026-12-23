package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.browse.state.SourceNotice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SourceNoticeEffectTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the removal stays on screen with its undo until it is used`() {
        val calls = mutableListOf<String>()

        composeRule.setContent {
            var notice by remember { mutableStateOf<SourceNotice?>(SourceNotice.REMOVED) }
            val snackbar = remember { SnackbarHostState() }

            TachiTheme(dynamicColor = false) {
                notice?.let { shown ->
                    SourceNoticeEffect(
                        notice = shown,
                        snackbar = snackbar,
                        onShow = {
                            calls += "shown"
                            notice = null
                        },
                        onUndo = { calls += "undo" },
                    )
                }

                SnackbarHost(snackbar)
            }
        }

        composeRule.onNodeWithText("Undo").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("undo", "shown"), calls)
    }

    @Test
    fun `a second removal gets a message of its own`() {
        val snackbar = SnackbarHostState()
        var removals by mutableIntStateOf(1)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SourceNoticeEffect(
                    notice = SourceNotice.REMOVED,
                    snackbar = snackbar,
                    onShow = {},
                    onUndo = {},
                    removals = removals,
                )
                SnackbarHost(snackbar)
            }
        }

        composeRule.waitForIdle()
        val first = snackbar.currentSnackbarData

        removals = 2
        composeRule.waitForIdle()

        assertNotNull(snackbar.currentSnackbarData)
        assertNotSame(first, snackbar.currentSnackbarData)
    }
}
