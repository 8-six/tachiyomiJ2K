package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelState
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w452dp-h1600dp-450dpi", fontScale = 0.85f)
class SettingsNovelReaderContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<SettingsEvent>()

    // The page stays composed across show() calls, as a state change from the view model would reach it.
    private var state by mutableStateOf(SettingsUiState())

    private var isShown = false

    @Test
    fun `the page opens on manga and the novel tab swaps the rows`() {
        show()

        composeRule.onNodeWithText("Manga").assertIsSelected()
        composeRule.onAllNodesWithText("Text size").assertCountEquals(0)

        composeRule.onNodeWithText("Novel").performClick()

        composeRule.onNodeWithText("Novel").assertIsSelected()
        composeRule.onNodeWithText("Text size").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("Double tap animation speed").assertCountEquals(0)

        composeRule.onNodeWithText("Manga").performClick()

        composeRule.onAllNodesWithText("Text size").assertCountEquals(0)
    }

    @Test
    fun `a search hit on a novel row opens the novel tab`() {
        show(highlightKey = SettingsNovelItems.paragraphIndent.key)

        composeRule.onNodeWithText("Novel").assertIsSelected()
        composeRule.onNodeWithText("Paragraph indent").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a size row sends the stored value, not the position`() {
        show(highlightKey = SettingsNovelItems.textSize.key)

        composeRule.onNodeWithText("Text size").performScrollTo().performClick()
        composeRule.onNodeWithText("20 sp").performScrollTo().performClick()

        assertEquals(SettingsEvent.NovelChoiceChanged(SettingsNovelChoice.TEXT_SIZE, value = 20), events.last())
    }

    @Test
    fun `page animation shows only in the paged mode and invert only with volume keys`() {
        show(highlightKey = SettingsNovelItems.readingMode.key)

        composeRule.onAllNodesWithText("Animate page turns").assertCountEquals(0)
        composeRule.onAllNodesWithText("Invert volume keys").assertCountEquals(0)

        show(
            highlightKey = SettingsNovelItems.readingMode.key,
            novel =
                SettingsNovelState(
                    toggles =
                        SettingsNovelToggle.entries.associateWith { it.isOnByDefault } +
                            (SettingsNovelToggle.VOLUME_KEYS to true),
                    choices =
                        SettingsNovelChoice.entries.associateWith { it.default } +
                            (SettingsNovelChoice.READING_MODE to 2),
                ),
        )

        composeRule.onNodeWithText("Animate page turns").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Invert volume keys").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a switch sends its new state`() {
        show(highlightKey = SettingsNovelItems.bionicReading.key)

        composeRule.onNodeWithText("Bionic reading").performScrollTo().performClick()

        assertEquals(
            SettingsEvent.NovelToggleChanged(SettingsNovelToggle.BIONIC_READING, isEnabled = true),
            events.last(),
        )
    }

    private fun show(
        highlightKey: String? = null,
        novel: SettingsNovelState = SettingsNovelState(),
    ) {
        state = SettingsUiState(novel = novel)

        if (isShown) {
            composeRule.waitForIdle()

            return
        }

        isShown = true
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsReaderContent(state = state, onEvent = events::add, onBack = {}, highlightKey = highlightKey)
            }
        }
    }
}
