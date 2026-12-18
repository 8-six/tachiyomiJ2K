package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderState
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h1600dp-xhdpi")
class SettingsReaderContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<SettingsEvent>()

    @Test
    fun `a list row sends the value j2k stores, not the position`() {
        show(SettingsReaderState())

        composeRule.onNodeWithText("Default orientation").performScrollTo().performClick()
        composeRule.onNodeWithText("Portrait").performClick()

        assertEquals(SettingsEvent.ReaderChoiceChanged(SettingsReaderChoice.ORIENTATION, value = 16), events.last())
    }

    @Test
    fun `a switch sends its new state`() {
        show(SettingsReaderState())

        composeRule.onNodeWithText("Skip chapters marked read").performScrollTo().performClick()

        assertEquals(
            SettingsEvent.ReaderToggleChanged(SettingsReaderToggle.SKIP_READ, isEnabled = true),
            events.last(),
        )
    }

    @Test
    fun `rows that depend on another one hide with it, as in j2k`() {
        show(SettingsReaderState())

        composeRule.onAllNodesWithText("Invert volume keys").assertCountEquals(0)
        composeRule.onAllNodesWithText("Flash duration").assertCountEquals(0)
        composeRule.onNodeWithText("Split double pages in portrait").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `single page hides the double page rows`() {
        show(
            SettingsReaderState(
                choices =
                    SettingsReaderChoice.entries.associateWith { it.default } +
                        (SettingsReaderChoice.PAGE_LAYOUT to 0),
                toggles =
                    SettingsReaderToggle.entries.associateWith { it.isOnByDefault } +
                        (SettingsReaderToggle.VOLUME_KEYS to true),
            ),
        )

        composeRule.onAllNodesWithText("Split double pages in portrait").assertCountEquals(0)
        composeRule.onNodeWithText("Invert volume keys").performScrollTo().assertIsDisplayed()
    }

    private fun show(reader: SettingsReaderState) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsReaderContent(state = SettingsUiState(reader = reader), onEvent = events::add, onBack = {})
            }
        }
    }
}
