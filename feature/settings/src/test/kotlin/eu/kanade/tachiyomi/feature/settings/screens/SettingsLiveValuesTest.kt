package eu.kanade.tachiyomi.feature.settings.screens

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemePaletteStyle
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadState
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryCategory
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryState
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelColor
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelFont
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelState
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderState
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsSecurityState
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.search
import eu.kanade.tachiyomi.feature.settings.state.settingsSearchIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The values search looks through are the ones the rows show. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w452dp-h1600dp-450dpi", fontScale = 0.85f)
class SettingsLiveValuesTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val application = RuntimeEnvironment.getApplication() as Application

    // Every row that depends on another one shows, and no value is the row's first option by accident.
    private val state =
        SettingsUiState(
            startingTab = -2,
            paletteStyle = ThemePaletteStyle.TONAL_SPOT,
            extensionStoreCount = 3,
            library =
                SettingsLibraryState(
                    defaultCategory = 7,
                    updateCategories = setOf("7"),
                    webhookUrl = "https://example.com/secret-token",
                    categories = listOf(SettingsLibraryCategory(id = 7, name = "Weekend shelf")),
                ),
            reader =
                SettingsReaderState(
                    toggles =
                        SettingsReaderToggle.entries.associateWith { it.isOnByDefault } +
                            (SettingsReaderToggle.FLASH to true),
                    lutName = "warm.cube",
                    isLutAvailable = true,
                ),
            novel =
                SettingsNovelState(
                    colors = mapOf(SettingsNovelColor.BACKGROUND to -1, SettingsNovelColor.TEXT to 0xFF123456.toInt()),
                    font = "file:Book_Face.ttf",
                    importedFonts = listOf(SettingsNovelFont(name = "Book_Face.ttf", label = "Book Face")),
                ),
            downloads =
                SettingsDownloadState(
                    toggles = mapOf(SettingsDownloadToggle.DOWNLOAD_NEW to true),
                    choices = mapOf(SettingsDownloadChoice.REMOVE_AFTER_READ to 2),
                    location = "primary:Manga archive",
                    usedBytes = 5_000_000L,
                ),
            backup =
                SettingsBackupState(
                    choices = mapOf(SettingsBackupChoice.INTERVAL to 48),
                    location = "primary:Safe place",
                ),
            security = SettingsSecurityState(isAppLockEnabled = true),
        )

    private val advanced = SettingsAdvancedUiState(chapterCacheBytes = 1_000_000L, dohProvider = 4)

    private val live =
        settingsLiveTexts(
            context = application,
            resources = application.resources,
            state = state,
            advanced = advanced,
        )

    private val index = settingsSearchIndex(resources = application.resources, live = live)

    @Test
    fun `every value belongs to a row search knows`() {
        assertEquals(emptySet<String>(), live.values.keys - SettingsItems.all.map { it.key }.toSet())
    }

    @Test
    fun `appearance rows show the indexed values`() = assertValuesShow(SettingsSection.APPEARANCE)

    @Test
    fun `library rows show the indexed values`() = assertValuesShow(SettingsSection.LIBRARY)

    @Test
    fun `recents rows show the indexed values`() = assertValuesShow(SettingsSection.RECENTS)

    @Test
    fun `reading rows show the indexed values`() = assertValuesShow(SettingsSection.READER)

    @Test
    fun `sources rows show the indexed values`() = assertValuesShow(SettingsSection.SOURCES)

    @Test
    fun `downloads rows show the indexed values`() = assertValuesShow(SettingsSection.DOWNLOADS)

    @Test
    fun `storage rows show the indexed values`() = assertValuesShow(SettingsSection.STORAGE)

    @Test
    fun `backup rows show the indexed values`() = assertValuesShow(SettingsSection.BACKUP)

    @Test
    fun `security rows show the indexed values`() = assertValuesShow(SettingsSection.SECURITY)

    @Test
    fun `advanced rows show the indexed values`() = assertValuesShow(SettingsSection.ADVANCED)

    @Test
    fun `about rows show the indexed values`() = assertValuesShow(SettingsSection.ABOUT)

    @Test
    fun `search finds rows by what they show right now`() {
        listOf(
            "weekend shelf" to SettingsItems.defaultCategory.key,
            "manga archive" to "download_directory",
            "safe place" to "backup_directory",
            "warm.cube" to SettingsReaderItems.lut.key,
            "#123456" to SettingsNovelColor.TEXT.item.key,
            "book face" to "novel_font",
            "3 repositories" to "pref_edit_extension_repos",
            "quad9" to "doh_provider",
        ).forEach { (query, key) ->
            assertTrue("$query finds $key", key in index.search(query).map { it.key })
        }
    }

    @Test
    fun `the webhook address is not searchable`() {
        assertTrue(index.search("secret-token").isEmpty())
        assertFalse(SettingsItems.webhookUrl.key in live.values)
    }

    @Test
    fun `the categories row is named after what it does`() {
        val empty =
            settingsLiveTexts(
                context = application,
                resources = application.resources,
                state = SettingsUiState(),
                advanced = advanced,
            )
        val titleOf = { titles: Map<String, String> -> titles[SettingsItems.editCategories.key] }

        assertEquals("Edit categories", titleOf(live.titles))
        assertEquals("Add categories", titleOf(empty.titles))
    }

    private fun assertValuesShow(section: SettingsSection) {
        // These two show only on a screen with a cutout.
        val cutouts = setOf(SettingsReaderItems.landscapeCutout.key, SettingsReaderItems.pagerCutout.key)
        val keys =
            SettingsItems.all
                .filter { item -> item.section == section && item.key in live.values && item.key !in cutouts }
                .map { item -> item.key }

        var highlighted by mutableStateOf(keys.first())

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                key(highlighted) { Page(section = section, highlightKey = highlighted) }
            }
        }

        val missing =
            keys.filterNot { key ->
                highlighted = key
                composeRule.waitForIdle()

                val value = live.values.getValue(key)

                composeRule.onAllNodes(hasText(value, substring = true)).fetchSemanticsNodes().isNotEmpty()
            }

        assertEquals(emptyList<String>(), missing)
    }

    @Composable
    private fun Page(
        section: SettingsSection,
        highlightKey: String,
    ) {
        when (section) {
            SettingsSection.APPEARANCE -> {
                SettingsAppearanceContent(state = state, onEvent = {}, onBack = {}, highlightKey = highlightKey)
            }

            SettingsSection.LIBRARY -> {
                SettingsLibraryContent(state = state, onEvent = {}, onBack = {}, highlightKey = highlightKey)
            }

            SettingsSection.RECENTS -> {
                SettingsRecentsContent(state = state, onEvent = {}, onBack = {}, highlightKey = highlightKey)
            }

            SettingsSection.READER -> {
                SettingsReaderContent(state = state, onEvent = {}, onBack = {}, highlightKey = highlightKey)
            }

            SettingsSection.SOURCES -> {
                SettingsSourcesContent(state = state, onEvent = {}, onBack = {}, highlightKey = highlightKey)
            }

            SettingsSection.DOWNLOADS -> {
                SettingsDownloadsContent(state = state, onEvent = {}, onBack = {}, highlightKey = highlightKey)
            }

            SettingsSection.STORAGE -> {
                SettingsStorageContent(
                    state = state,
                    advanced = advanced,
                    onEvent = {},
                    onAdvancedEvent = {},
                    onBack = {},
                    highlightKey = highlightKey,
                )
            }

            SettingsSection.BACKUP -> {
                SettingsBackupContent(
                    state = state,
                    backup = SettingsBackupUiState(),
                    onEvent = {},
                    onAction = {},
                    onBack = {},
                    highlightKey = highlightKey,
                )
            }

            SettingsSection.SECURITY -> {
                SettingsSecurityContent(state = state, onEvent = {}, onBack = {}, highlightKey = highlightKey)
            }

            SettingsSection.ADVANCED -> {
                SettingsAdvancedContent(
                    onImportLegacy = {},
                    onBack = {},
                    state = advanced,
                    highlightKey = highlightKey,
                    onEvent = {},
                )
            }

            SettingsSection.ABOUT -> {
                SettingsAppUpdateContent(state = state, onEvent = {}, highlightKey = highlightKey)
            }

            SettingsSection.MAIN, SettingsSection.TRACKING -> {
                error("$section has no rows here")
            }
        }
    }
}
