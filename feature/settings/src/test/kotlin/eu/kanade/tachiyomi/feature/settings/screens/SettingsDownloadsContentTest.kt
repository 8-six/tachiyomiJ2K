package eu.kanade.tachiyomi.feature.settings.screens

import android.text.format.Formatter
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SETTINGS_SLIDER_TAG
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadState
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h1800dp-mdpi", fontScale = 0.85f)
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
            events.filterNot { event -> event in PAGE_LOADS },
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

    @Test
    fun `the page asks for the categories and the storage size as it opens`() {
        showDownloads(SettingsDownloadState())

        composeRule.waitForIdle()

        assertTrue(events.containsAll(PAGE_LOADS))
    }

    @Test
    fun `storage usage shows j2k's summary until the size is known, then the total, and opens the storage page`() {
        showDownloads(SettingsDownloadState())

        composeRule.onNodeWithText(string(R.string.storage_usage_summary)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.storage_usage)).performClick()

        assertEquals(SettingsEvent.StorageUsageRequested, events.last())
    }

    @Test
    fun `storage usage shows the size of the downloads`() {
        showDownloads(SettingsDownloadState(usedBytes = 2_048L))

        val size = Formatter.formatShortFileSize(RuntimeEnvironment.getApplication(), 2_048L)

        composeRule.onNodeWithText(string(R.string.storage_usage_total, size)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.storage_usage_summary)).assertDoesNotExist()
    }

    @Test
    fun `concurrency sliders show j2k's defaults and send the dragged value`() {
        showDownloads(SettingsDownloadState())

        composeRule.onNodeWithText(plural(id = R.plurals.num_sources, count = 5)).assertIsDisplayed()
        composeRule.onNodeWithText(plural(id = R.plurals.num_pages, count = 5)).assertIsDisplayed()

        composeRule
            .onNodeWithTag(SETTINGS_SLIDER_TAG + SettingsDownloadChoice.CONCURRENT_SOURCES.item.key)
            .performSemanticsAction(SemanticsActions.SetProgress) { setProgress -> assertTrue(setProgress(2f)) }

        composeRule
            .onNodeWithTag(SETTINGS_SLIDER_TAG + SettingsDownloadChoice.CONCURRENT_PAGES.item.key)
            .performSemanticsAction(SemanticsActions.SetProgress) { setProgress -> assertTrue(setProgress(15f)) }

        assertEquals(
            listOf(
                SettingsEvent.DownloadChoiceChanged(SettingsDownloadChoice.CONCURRENT_SOURCES, 2),
                SettingsEvent.DownloadChoiceChanged(SettingsDownloadChoice.CONCURRENT_PAGES, 15),
            ),
            events.filterNot { event -> event in PAGE_LOADS },
        )
    }

    @Test
    fun `a changed slider shows its value and restores j2k's default`() {
        val key = SettingsDownloadChoice.CONCURRENT_SOURCES.item.key

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsDownloadsContent(
                    state =
                        SettingsUiState(
                            downloads =
                                SettingsDownloadState(choices = mapOf(SettingsDownloadChoice.CONCURRENT_SOURCES to 1)),
                            modifiedKeys = setOf(key),
                        ),
                    onEvent = { event -> events += event },
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText(plural(id = R.plurals.num_sources, count = 1)).assertIsDisplayed()
        val restore = string(R.string.restore_default_, plural(id = R.plurals.num_sources, count = 5))

        composeRule.onNodeWithContentDescription(restore).performClick()

        assertEquals(SettingsEvent.RestoreDefault(key), events.last())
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
        vararg args: Any,
    ): String = RuntimeEnvironment.getApplication().getString(id, *args)

    private fun plural(
        @PluralsRes id: Int,
        count: Int,
    ): String = RuntimeEnvironment.getApplication().resources.getQuantityString(id, count, count)

    private companion object {
        val PAGE_LOADS = listOf(SettingsEvent.CategoriesRequested, SettingsEvent.DownloadUsageRequested)
    }
}
