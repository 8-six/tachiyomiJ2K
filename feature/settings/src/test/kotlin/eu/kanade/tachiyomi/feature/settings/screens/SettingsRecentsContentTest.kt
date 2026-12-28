package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.preferences.GroupType
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w452dp-h985dp-mdpi")
class SettingsRecentsContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<SettingsEvent>()

    @Test
    fun `a choice of the download button is reported`() {
        show()

        composeRule.onNodeWithText("Show download button").performClick()
        composeRule.onNodeWithText("Only unread").performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf<SettingsEvent>(SettingsEvent.RecentsDownloadButtonChanged(ShowRecentsDls.OnlyUnread)),
            events,
        )
    }

    @Test
    fun `a choice of the history grouping is reported`() {
        show()

        composeRule.onNodeWithText("Group chapters together").performClick()
        composeRule.onNodeWithText("By day").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<SettingsEvent>(SettingsEvent.HistoryGroupingChanged(GroupType.ByDay)), events)
    }

    @Test
    fun `the history is cleared only after it is confirmed`() {
        show()

        composeRule.onNodeWithText("Clear history").performClick()
        assertEquals(emptyList<SettingsEvent>(), events)

        composeRule.onNodeWithTag(SETTINGS_CLEAR_HISTORY_CONFIRM_TAG).performClick()
        assertEquals(listOf<SettingsEvent>(SettingsEvent.HistoryClearConfirmed), events)
    }

    private fun show() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsRecentsContent(state = SettingsUiState(), onEvent = { event -> events += event }, onBack = {})
            }
        }
    }
}
