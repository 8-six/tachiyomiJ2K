package eu.kanade.tachiyomi.feature.settings.screens

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadState
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1800dp-mdpi")
class SettingsDownloadsContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<SettingsEvent>()

    @Test
    fun `location shows the folder and asks for the storage page`() {
        showDownloads(SettingsDownloadState(location = "primary:Tachi/downloads"))

        composeRule.onNodeWithText("primary:Tachi/downloads").performClick()

        assertEquals(SettingsEvent.DownloadLocationRequested, events.last())
    }

    @Test
    fun `switches and lists send j2k's values`() {
        showDownloads(SettingsDownloadState())

        composeRule.onNodeWithText(string(R.string.save_chapters_as_cbz)).performClick()
        composeRule.onNodeWithText(string(R.string.auto_download_while_reading)).performClick()
        val nextThree =
            RuntimeEnvironment
                .getApplication()
                .resources
                .getQuantityString(R.plurals.next_unread_chapters, 3, 3)

        composeRule.onNodeWithText(nextThree).performClick()

        assertEquals(
            listOf(
                SettingsEvent.DownloadToggleChanged(SettingsDownloadToggle.SAVE_AS_CBZ, false),
                SettingsEvent.DownloadChoiceChanged(SettingsDownloadChoice.DOWNLOAD_AHEAD, 3),
            ),
            events.filterNot { event -> event == SettingsEvent.CategoriesRequested },
        )
    }

    @Test
    fun `conditional rows follow their switch and list, as in j2k`() {
        showDownloads(SettingsDownloadState())

        composeRule.onNodeWithText(string(R.string.pref_remove_exclude_categories)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.categories)).assertDoesNotExist()
    }

    @Test
    fun `excluded and download new categories show once their rows are on`() {
        showDownloads(
            SettingsDownloadState(
                toggles = mapOf(SettingsDownloadToggle.DOWNLOAD_NEW to true),
                choices = mapOf(SettingsDownloadChoice.REMOVE_AFTER_READ to 0),
            ),
        )

        composeRule.onNodeWithText(string(R.string.pref_remove_exclude_categories)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.categories)).assertIsDisplayed()
    }

    @Test
    fun `browse hides automatic updates while checking is off`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsBrowseContent(
                    state =
                        SettingsUiState(
                            browse =
                                SettingsBrowseState(
                                    toggles = mapOf(SettingsBrowseToggle.CHECK_EXTENSION_UPDATES to false),
                                ),
                        ),
                    onEvent = { event -> events += event },
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText(string(R.string.auto_update_extensions)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.pinned_only)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.sources_to_search)).performClick()
        composeRule.onNodeWithText(string(R.string.pinned_only)).performClick()

        assertEquals(
            listOf<SettingsEvent>(SettingsEvent.BrowseToggleChanged(SettingsBrowseToggle.ONLY_SEARCH_PINNED, true)),
            events,
        )
    }

    private fun showDownloads(downloads: SettingsDownloadState) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsDownloadsContent(
                    state = SettingsUiState(downloads = downloads),
                    onEvent = { event -> events += event },
                    onBack = {},
                )
            }
        }
    }

    private fun string(
        @StringRes id: Int,
    ): String = RuntimeEnvironment.getApplication().getString(id)
}
