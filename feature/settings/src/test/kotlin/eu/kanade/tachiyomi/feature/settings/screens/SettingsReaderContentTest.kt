package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsLutStatus
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderSet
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
@Config(qualifiers = "w452dp-h1600dp-450dpi", fontScale = 0.85f)
class SettingsReaderContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<SettingsEvent>()

    @Test
    fun `a list row sends the value j2k stores, not the position`() {
        show(SettingsReaderState())

        composeRule.onNodeWithText("Default orientation").performScrollTo().performClick()
        composeRule.onNodeWithText("Portrait").performClick()
        composeRule.waitForIdle()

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

    @Test
    fun `the button row keeps j2k's chapter list button it does not offer`() {
        show(SettingsReaderState())

        composeRule.onNodeWithText("Buttons at bottom of reader").performScrollTo().performClick()
        composeRule.onNodeWithText("Rotation").performClick()
        composeRule.onNodeWithText("Open in WebView").performClick()
        composeRule.onNodeWithText("OK").performClick()

        assertEquals(
            SettingsEvent.ReaderSetChanged(SettingsReaderSet.BOTTOM_BUTTONS, setOf("vc", "rot", "pl", "cbw")),
            events.last(),
        )
    }

    @Test
    fun `the bar height and side hide when no reading mode uses the vertical bar`() {
        show(SettingsReaderState())

        composeRule.onNodeWithText("Vertical bar height").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Place vertical bar").performScrollTo().performClick()
        composeRule.onNodeWithText("Left").performScrollTo().performClick()

        assertEquals(
            SettingsEvent.ReaderChoiceChanged(SettingsReaderChoice.VERTICAL_SEEKBAR_SIDE, value = 1),
            events.last(),
        )
    }

    @Test
    fun `with no vertical bar modes the height and side rows are gone`() {
        show(SettingsReaderState(sets = mapOf(SettingsReaderSet.VERTICAL_SEEKBAR_MODES to emptySet())))

        composeRule.onNodeWithText("Use vertical progress bar for").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("Vertical bar height").assertCountEquals(0)
        composeRule.onAllNodesWithText("Place vertical bar").assertCountEquals(0)
    }

    @Test
    fun `hdr and the lut file show only where the reader can use them`() {
        show(SettingsReaderState())

        composeRule.onAllNodesWithText("HDR pages").assertCountEquals(0)
        composeRule.onAllNodesWithText("Color LUT file (.cube)").assertCountEquals(0)
    }

    @Test
    fun `the lut row names the file and says a bad file was not loaded`() {
        show(
            SettingsReaderState(
                isHdrAvailable = true,
                isLutAvailable = true,
                lutName = "warm.cube",
                lutStatus = SettingsLutStatus.INVALID,
            ),
        )

        composeRule.onNodeWithText("HDR pages").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("warm.cube").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag(SETTINGS_LUT_STATUS_TAG).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Not a usable .cube LUT file").assertIsDisplayed()
    }

    @Test
    fun `chapter transition sends its switch`() {
        show(SettingsReaderState())

        composeRule.onNodeWithText("Always show chapter transition").performScrollTo().performClick()

        assertEquals(
            SettingsEvent.ReaderToggleChanged(
                SettingsReaderToggle.ALWAYS_SHOW_CHAPTER_TRANSITION,
                isEnabled = false,
            ),
            events.last(),
        )
    }

    @Test
    fun `the bottom buttons row says some buttons move elsewhere`() {
        show(SettingsReaderState())

        composeRule
            .onNodeWithText("Certain buttons can be found in other places if disabled here")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `save pages separately sends its switch`() {
        show(SettingsReaderState())

        composeRule.onNodeWithText("Save pages in separate folders").performScrollTo().performClick()

        assertEquals(
            SettingsEvent.ReaderToggleChanged(SettingsReaderToggle.SAVE_PAGES_SEPARATELY, isEnabled = true),
            events.last(),
        )
    }

    private fun show(reader: SettingsReaderState) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsReaderContent(state = SettingsUiState(reader = reader), onEvent = events::add, onBack = {})
            }
        }
    }
}
