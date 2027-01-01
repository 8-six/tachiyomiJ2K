package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.browse.SourceSettingChange
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem
import eu.kanade.tachiyomi.domain.browse.SourceSettingOption
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_SETTING_CONFIRM_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_SETTING_TEXT_FIELD_TAG
import eu.kanade.tachiyomi.feature.browse.components.sourceSettingOptionTag
import eu.kanade.tachiyomi.feature.browse.state.SourceSettingsEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceSettingsNotice
import eu.kanade.tachiyomi.feature.browse.state.SourceSettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class SourceSettingsContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `rows show their title and the summary or the current value`() {
        show(LOADED)

        composeRule.onNodeWithText("Show adult titles").assertIsDisplayed()
        composeRule.onNodeWithText("Original").assertIsDisplayed()
        composeRule.onNodeWithText("English, Spanish").assertIsDisplayed()
        composeRule.onNodeWithText("Only for logged in users").assertIsDisplayed()
    }

    @Test
    fun `a switch and a checkbox change in place`() {
        val events = mutableListOf<SourceSettingsEvent>()

        show(LOADED, onEvent = { events += it })
        composeRule.onNodeWithTag(sourceSettingTag(NSFW.key)).performClick()
        composeRule.onNodeWithTag(sourceSettingTag(SPLIT.key)).performClick()

        assertEquals(
            listOf(
                SourceSettingsEvent.Changed(SourceSettingChange.Checked(key = NSFW.key, isChecked = false)),
                SourceSettingsEvent.Changed(SourceSettingChange.Checked(key = SPLIT.key, isChecked = true)),
            ),
            events,
        )
    }

    @Test
    fun `list and text rows open their picker and a disabled row does nothing`() {
        val events = mutableListOf<SourceSettingsEvent>()

        show(LOADED, onEvent = { events += it })
        composeRule.onNodeWithTag(sourceSettingTag(QUALITY.key)).performClick()
        composeRule.onNodeWithTag(sourceSettingTag(TOKEN.key)).performClick()

        assertEquals(listOf<SourceSettingsEvent>(SourceSettingsEvent.DialogOpened(QUALITY.key)), events)
    }

    @Test
    fun `picking an option of a list stores it`() {
        val events = mutableListOf<SourceSettingsEvent>()

        show(LOADED.copy(openDialog = QUALITY.key), onEvent = { events += it })
        composeRule.onNodeWithText("Data saver").performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf(SourceSettingsEvent.Changed(SourceSettingChange.Selected(key = QUALITY.key, value = "low"))),
            events,
        )
    }

    @Test
    fun `a multi select is stored only on confirm`() {
        val events = mutableListOf<SourceSettingsEvent>()

        show(LOADED.copy(openDialog = LANGUAGES.key), onEvent = { events += it })
        composeRule.onNodeWithTag(sourceSettingOptionTag("es")).performClick()
        composeRule.onNodeWithTag(sourceSettingOptionTag("pt")).performClick()
        composeRule.onNodeWithTag(SOURCE_SETTING_CONFIRM_TAG).performClick()

        assertEquals(
            listOf(
                SourceSettingsEvent.Changed(
                    SourceSettingChange.MultiSelected(key = LANGUAGES.key, values = setOf("en", "pt")),
                ),
            ),
            events,
        )
    }

    @Test
    fun `a text setting stores what was typed`() {
        val events = mutableListOf<SourceSettingsEvent>()

        show(LOADED.copy(openDialog = USER.key), onEvent = { events += it })
        composeRule.onNodeWithTag(SOURCE_SETTING_TEXT_FIELD_TAG).performTextReplacement("reader")
        composeRule.onNodeWithTag(SOURCE_SETTING_CONFIRM_TAG).performClick()

        assertEquals(
            listOf(SourceSettingsEvent.Changed(SourceSettingChange.TextChanged(key = USER.key, text = "reader"))),
            events,
        )
    }

    @Test
    fun `a source without settings still clears its cookies`() {
        val events = mutableListOf<SourceSettingsEvent>()

        show(SourceSettingsUiState(isLoading = false), onEvent = { events += it })
        composeRule.onNodeWithText("Clear cookies").performClick()

        assertEquals(listOf<SourceSettingsEvent>(SourceSettingsEvent.ClearCookiesClicked), events)
    }

    @Test
    fun `the cookies cleared are counted`() {
        show(LOADED.copy(notice = SourceSettingsNotice.CookiesCleared(2)))

        composeRule.onNodeWithText("2 cookies cleared").assertIsDisplayed()
    }

    @Test
    fun `unreadable settings say so`() {
        show(SourceSettingsUiState(isLoading = false, isUnavailable = true))

        composeRule.onNodeWithText("The settings of this source could not be loaded").assertIsDisplayed()
    }

    @Test
    fun `a failed write shows a snackbar and clears the notice`() {
        val events = mutableListOf<SourceSettingsEvent>()

        show(LOADED.copy(notice = SourceSettingsNotice.SaveFailed), onEvent = { events += it })

        composeRule.onNodeWithText("The setting could not be saved").assertIsDisplayed()
        assertEquals(listOf<SourceSettingsEvent>(SourceSettingsEvent.NoticeShown), events)
    }

    private fun show(
        state: SourceSettingsUiState,
        onEvent: (SourceSettingsEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SourceSettingsContent(state = state, title = "MangaDex", onEvent = onEvent, onBack = {})
            }
        }
    }

    internal companion object {
        val NSFW = SourceSettingItem.Switch(key = "nsfw", title = "Show adult titles", isChecked = true)
        val SPLIT = SourceSettingItem.Checkbox(key = "split", title = "Split tall images", isChecked = false)
        val QUALITY =
            SourceSettingItem.Select(
                key = "quality",
                title = "Image quality",
                options =
                    listOf(
                        SourceSettingOption(label = "Original", value = "high"),
                        SourceSettingOption(label = "Data saver", value = "low"),
                    ),
                value = "high",
            )
        val LANGUAGES =
            SourceSettingItem.MultiSelect(
                key = "languages",
                title = "Languages",
                options =
                    listOf(
                        SourceSettingOption(label = "English", value = "en"),
                        SourceSettingOption(label = "Spanish", value = "es"),
                        SourceSettingOption(label = "Portuguese", value = "pt"),
                    ),
                values = setOf("en", "es"),
            )
        val USER = SourceSettingItem.EditText(key = "user", title = "User name", text = "")
        val TOKEN =
            SourceSettingItem.EditText(
                key = "token",
                title = "Token",
                text = "",
                summary = "Only for logged in users",
                isEnabled = false,
            )
        val LOADED =
            SourceSettingsUiState(isLoading = false, items = listOf(NSFW, SPLIT, QUALITY, LANGUAGES, USER, TOKEN))
    }
}
