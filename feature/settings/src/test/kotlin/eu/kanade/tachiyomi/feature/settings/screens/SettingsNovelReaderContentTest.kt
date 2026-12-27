package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.NOVEL_COLOR_CONFIRM_TAG
import eu.kanade.tachiyomi.core.ui.components.NOVEL_COLOR_FIELD_TAG
import eu.kanade.tachiyomi.core.ui.components.NOVEL_LOW_CONTRAST_TAG
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelColor
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelFont
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelFontStatus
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
    fun `the page opens on manga and the novel button swaps the rows`() {
        show()

        composeRule.onNodeWithText("Manga").assertIsOn()
        composeRule.onAllNodesWithText("Text size").assertCountEquals(0)

        composeRule.onNodeWithText("Novel").performClick()

        composeRule.onNodeWithText("Novel").assertIsOn()
        composeRule.onNodeWithText("Text size").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("Double tap animation speed").assertCountEquals(0)

        composeRule.onNodeWithText("Manga").performClick()

        composeRule.onAllNodesWithText("Text size").assertCountEquals(0)
    }

    @Test
    fun `a search hit on a novel row opens the novel button`() {
        show(highlightKey = SettingsNovelItems.paragraphIndent.key)

        composeRule.onNodeWithText("Novel").assertIsOn()
        composeRule.onNodeWithText("Paragraph indent").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a size row sends the stored value, not the position`() {
        show(highlightKey = SettingsNovelItems.textSize.key)

        composeRule.onNodeWithText("Text size").performScrollTo().performClick()
        composeRule.onNodeWithText("20 sp").performScrollTo().performClick()
        composeRule.waitForIdle()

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

    @Test
    fun `the theme row stores the reader's own values`() {
        show(highlightKey = SettingsNovelItems.theme.key)

        composeRule.onNodeWithText("App theme").performScrollTo().performClick()
        composeRule.onNodeWithText("Custom").performScrollTo().performClick()

        // NovelReaderTheme.CUSTOM of the novel reader.
        composeRule.waitForIdle()

        assertEquals(SettingsEvent.NovelChoiceChanged(SettingsNovelChoice.THEME, value = 5), events.last())
    }

    @Test
    fun `the custom colors show only for the custom theme`() {
        show(highlightKey = SettingsNovelItems.theme.key)

        composeRule.onAllNodesWithText("Background color").assertCountEquals(0)

        show(highlightKey = SettingsNovelItems.theme.key, novel = custom())

        composeRule.onNodeWithText("Background color").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("#F4ECD8").assertIsDisplayed()
        composeRule.onNodeWithText("Automatic").assertIsDisplayed()
        composeRule.onNodeWithTag(NOVEL_LOW_CONTRAST_TAG).assertDoesNotExist()
    }

    @Test
    fun `a background is typed as a hex code and stored opaque`() {
        show(highlightKey = SettingsNovelItems.theme.key, novel = custom())

        composeRule.onNodeWithText("Background color").performScrollTo().performClick()
        composeRule.onNodeWithTag(NOVEL_COLOR_FIELD_TAG).performTextReplacement("102030")
        composeRule.onNodeWithTag(NOVEL_COLOR_CONFIRM_TAG).performClick()

        assertEquals(
            SettingsEvent.NovelColorChanged(SettingsNovelColor.BACKGROUND, value = 0xFF102030.toInt()),
            events.last(),
        )
    }

    @Test
    fun `a text color is warned about when it is hard to read and automatic stores zero`() {
        show(highlightKey = SettingsNovelItems.theme.key, novel = custom(text = 0xFFF2E6C9.toInt()))

        composeRule.onNodeWithTag(NOVEL_LOW_CONTRAST_TAG, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Text color").performClick()
        composeRule.onNodeWithText("Automatic").performClick()
        composeRule.onNodeWithTag(NOVEL_COLOR_CONFIRM_TAG).performClick()

        assertEquals(SettingsEvent.NovelColorChanged(SettingsNovelColor.TEXT, value = 0), events.last())
    }

    @Test
    fun `an imported font is offered with the bundled ones`() {
        show(highlightKey = SettingsNovelItems.font.key, novel = SettingsNovelState(importedFonts = listOf(BOOK)))

        composeRule.onNodeWithText("App font").performScrollTo().performClick()
        composeRule.onAllNodesWithText("Book Face").onLast().performClick()
        composeRule.waitForIdle()

        assertEquals(SettingsEvent.NovelFontChanged("file:Book_Face.ttf"), events.last())
    }

    @Test
    fun `an imported font is deleted from the list after confirming`() {
        show(highlightKey = SettingsNovelItems.font.key, novel = SettingsNovelState(importedFonts = listOf(BOOK)))

        composeRule.onNodeWithText("Imported fonts").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Delete Book Face").performClick()
        composeRule.onNodeWithText("Delete Book Face?").assertIsDisplayed()
        composeRule.onNodeWithText("Delete").performClick()

        assertEquals(SettingsEvent.NovelFontDeleteRequested("Book_Face.ttf"), events.last())
    }

    @Test
    fun `the import result shows under its row and the list only with a font`() {
        show(
            highlightKey = SettingsNovelItems.font.key,
            novel = SettingsNovelState(fontStatus = SettingsNovelFontStatus.NOT_A_FONT),
        )

        composeRule
            .onNodeWithText("Could not import the font: the file is not a usable font")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onAllNodesWithText("Imported fonts").assertCountEquals(0)
        assertEquals(SettingsEvent.NovelFontsRequested, events.first())
    }

    private fun custom(text: Int = 0) =
        SettingsNovelState(
            choices =
                SettingsNovelChoice.entries.associateWith { it.default } + (SettingsNovelChoice.THEME to 5),
            colors = SettingsNovelColor.entries.associateWith { it.default } + (SettingsNovelColor.TEXT to text),
        )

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

    private companion object {
        val BOOK = SettingsNovelFont(name = "Book_Face.ttf", label = "Book Face")
    }
}
