package eu.kanade.tachiyomi.feature.settings.state

import android.content.Context
import android.os.Looper
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
class SettingsDownloadsViewModelTest {
    private lateinit var preferences: Preferences

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        val shared = context.getSharedPreferences("settings-downloads-${System.nanoTime()}", Context.MODE_PRIVATE)

        preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
    }

    @Test
    fun `a fresh install shows j2k's download and browse defaults and nothing changed`() {
        val state = viewModel().state.value

        assertEquals(SettingsDownloadState().toggles, state.downloads.toggles)
        assertEquals(SettingsDownloadState().choices, state.downloads.choices)
        assertTrue(state.downloads.isOn(SettingsDownloadToggle.ONLY_OVER_WIFI))
        assertTrue(state.downloads.isOn(SettingsDownloadToggle.SAVE_AS_CBZ))
        assertEquals(-1, state.downloads.value(SettingsDownloadChoice.REMOVE_AFTER_READ))
        assertEquals(SettingsBrowseState(), state.browse)
        assertTrue(state.modifiedKeys.isEmpty())
    }

    @Test
    fun `the bound preferences use the keys of the rows`() {
        with(preferences) {
            assertEquals(downloadOnlyOverWifi().key(), SettingsDownloadToggle.ONLY_OVER_WIFI.item.key)
            assertEquals(saveChaptersAsCBZ().key(), SettingsDownloadToggle.SAVE_AS_CBZ.item.key)
            assertEquals(splitTallImages().key(), SettingsDownloadToggle.SPLIT_TALL_IMAGES.item.key)
            assertEquals(removeAfterMarkedAsRead().key(), SettingsDownloadToggle.REMOVE_WHEN_MARKED_READ.item.key)
            assertEquals(removeBookmarkedChapters().key(), SettingsDownloadToggle.REMOVE_BOOKMARKED.item.key)
            assertEquals(downloadNewChapters().key(), SettingsDownloadToggle.DOWNLOAD_NEW.item.key)
            assertEquals(removeAfterReadSlots().key(), SettingsDownloadChoice.REMOVE_AFTER_READ.item.key)
            assertEquals(autoDownloadWhileReading().key(), SettingsDownloadChoice.DOWNLOAD_AHEAD.item.key)
            assertEquals(deleteRemovedChapters().key(), SettingsDownloadChoice.DELETE_REMOVED.item.key)
            assertEquals(removeExcludeCategories().key(), SettingsDownloadItems.removeExcludedCategories.key)
            assertEquals(downloadNewChaptersInCategories().key(), SettingsDownloadItems.downloadNewCategories.key)
            assertEquals(downloadsDirectory().key(), SettingsDownloadItems.location.key)
            assertEquals(
                numberOfConcurrentSourceDownloads().key(),
                SettingsDownloadChoice.CONCURRENT_SOURCES.item.key,
            )
            assertEquals(numberOfConcurrentPageDownloads().key(), SettingsDownloadChoice.CONCURRENT_PAGES.item.key)
            assertEquals(hideInLibraryItems().key(), SettingsBrowseToggle.HIDE_IN_LIBRARY.item.key)
            assertEquals(showDuplicateInLibraryItems().key(), SettingsBrowseToggle.SHOW_DUPLICATES.item.key)
            assertEquals(automaticExtUpdates().key(), SettingsBrowseToggle.CHECK_EXTENSION_UPDATES.item.key)
            assertEquals(onlySearchPinned().key(), SettingsBrowseToggle.ONLY_SEARCH_PINNED.item.key)
            assertEquals(showBrowseSearchHistory().key(), SettingsBrowseToggle.SHOW_SEARCH_HISTORY.item.key)
            assertEquals(showNsfwSources().key(), SettingsBrowseToggle.SHOW_NSFW.item.key)
            assertEquals(autoUpdateExtensions().key(), SettingsBrowseItems.autoUpdateExtensions.key)
        }
    }

    @Test
    fun `download events persist j2k's keys and mark the rows`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.DownloadToggleChanged(SettingsDownloadToggle.ONLY_OVER_WIFI, false))
        viewModel.onEvent(SettingsEvent.DownloadToggleChanged(SettingsDownloadToggle.SPLIT_TALL_IMAGES, true))
        viewModel.onEvent(SettingsEvent.DownloadChoiceChanged(SettingsDownloadChoice.REMOVE_AFTER_READ, 1))
        viewModel.onEvent(SettingsEvent.DownloadChoiceChanged(SettingsDownloadChoice.DOWNLOAD_AHEAD, 5))
        viewModel.onEvent(SettingsEvent.RemoveExcludedCategoriesChanged(setOf("0", "3")))

        assertFalse(preferences.downloadOnlyOverWifi().get())
        assertTrue(preferences.splitTallImages().get())
        assertEquals(1, preferences.removeAfterReadSlots().get())
        assertEquals(5, preferences.autoDownloadWhileReading().get())
        assertEquals(setOf("0", "3"), preferences.removeExcludeCategories().get())
        assertEquals(
            setOf(
                SettingsDownloadItems.onlyOverWifi.key,
                SettingsDownloadItems.splitTallImages.key,
                SettingsDownloadItems.removeAfterRead.key,
                SettingsDownloadItems.downloadAhead.key,
                SettingsDownloadItems.removeExcludedCategories.key,
            ),
            viewModel.state.value.modifiedKeys,
        )
    }

    @Test
    fun `the concurrency sliders store j2k's keys, read 5 by default and restore it`() {
        val viewModel = viewModel()

        assertEquals(
            5,
            viewModel.state.value.downloads
                .value(SettingsDownloadChoice.CONCURRENT_SOURCES),
        )
        assertEquals(
            5,
            viewModel.state.value.downloads
                .value(SettingsDownloadChoice.CONCURRENT_PAGES),
        )

        viewModel.onEvent(SettingsEvent.DownloadChoiceChanged(SettingsDownloadChoice.CONCURRENT_SOURCES, 2))
        viewModel.onEvent(SettingsEvent.DownloadChoiceChanged(SettingsDownloadChoice.CONCURRENT_PAGES, 12))

        assertEquals(2, preferences.numberOfConcurrentSourceDownloads().get())
        assertEquals(12, preferences.numberOfConcurrentPageDownloads().get())
        assertEquals(
            setOf(SettingsDownloadItems.concurrentSources.key, SettingsDownloadItems.concurrentPages.key),
            viewModel.state.value.modifiedKeys,
        )

        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsDownloadItems.concurrentSources.key))

        assertEquals(5, preferences.numberOfConcurrentSourceDownloads().get())
        assertEquals(
            5,
            viewModel.state.value.downloads
                .value(SettingsDownloadChoice.CONCURRENT_SOURCES),
        )
    }

    @Test
    fun `the storage size loads when asked and survives a reload`() {
        var bytes = 1_024L
        val viewModel =
            SettingsViewModel(
                preferences = preferences,
                shizuku = ShizukuInstallCheck { true },
                downloadUsage = SettingsDownloadUsage { bytes },
            )

        assertNull(viewModel.state.value.downloads.usedBytes)

        viewModel.onEvent(SettingsEvent.DownloadUsageRequested)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(1_024L, viewModel.state.value.downloads.usedBytes)

        preferences.saveChaptersAsCBZ().set(false)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(1_024L, viewModel.state.value.downloads.usedBytes)

        bytes = 0L
        viewModel.onEvent(SettingsEvent.DownloadUsageRequested)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(0L, viewModel.state.value.downloads.usedBytes)
        assertTrue(SettingsDownloadItems.storageUsage.key in SettingsItems.actionKeys)
    }

    @Test
    fun `an unreadable downloads folder leaves the size unknown`() {
        val viewModel =
            SettingsViewModel(
                preferences = preferences,
                shizuku = ShizukuInstallCheck { true },
                downloadUsage = SettingsDownloadUsage { throw IOException("gone") },
            )

        viewModel.onEvent(SettingsEvent.DownloadUsageRequested)
        shadowOf(Looper.getMainLooper()).idle()

        assertNull(viewModel.state.value.downloads.usedBytes)
    }

    @Test
    fun `download new categories keep a category in one set and restore clears both`() {
        val viewModel = viewModel()
        val key = SettingsDownloadItems.downloadNewCategories.key

        viewModel.onEvent(SettingsEvent.DownloadNewCategoriesChanged(included = setOf("1", "2"), excluded = setOf("2")))

        assertEquals(setOf("1"), preferences.downloadNewChaptersInCategories().get())
        assertEquals(setOf("2"), preferences.excludeCategoriesInDownloadNew().get())
        assertEquals(setOf("1"), viewModel.state.value.downloads.downloadNewCategories)

        viewModel.onEvent(SettingsEvent.DownloadNewCategoriesChanged(included = emptySet(), excluded = setOf("2")))
        assertTrue(key in viewModel.state.value.modifiedKeys)

        viewModel.onEvent(SettingsEvent.RestoreDefault(key))

        assertEquals(emptySet<String>(), preferences.excludeCategoriesInDownloadNew().get())
        assertFalse(key in viewModel.state.value.modifiedKeys)
    }

    @Test
    fun `clear search history empties the recent searches and keeps saved ones`() {
        preferences.browseSearchHistory().set("""[{"id":1,"query":"one"}]""")
        preferences.savedSearches().set("""[{"id":2,"query":"two","name":"Saved"}]""")
        val viewModel = viewModel()

        assertTrue(viewModel.state.value.browse.hasSearchHistory)

        viewModel.onEvent(SettingsEvent.SearchHistoryCleared)
        shadowOf(Looper.getMainLooper()).idle()

        assertFalse(viewModel.state.value.browse.hasSearchHistory)
        assertFalse(hasStoredSearches(preferences.browseSearchHistory().get()))
        assertTrue(preferences.savedSearches().get().contains("Saved"))
        assertFalse(SettingsBrowseItems.clearSearchHistory.key in viewModel.state.value.modifiedKeys)
    }

    @Test
    fun `browse events persist j2k's keys and restore puts the default back`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.BrowseToggleChanged(SettingsBrowseToggle.SHOW_NSFW, false))
        viewModel.onEvent(SettingsEvent.BrowseToggleChanged(SettingsBrowseToggle.ONLY_SEARCH_PINNED, true))
        viewModel.onEvent(SettingsEvent.AutoUpdateExtensionsChanged(0))

        assertFalse(preferences.showNsfwSources().get())
        assertTrue(preferences.onlySearchPinned().get())
        assertEquals(0, preferences.autoUpdateExtensions().get())
        assertFalse(
            viewModel.state.value.browse
                .isOn(SettingsBrowseToggle.SHOW_NSFW),
        )

        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsBrowseItems.showNsfw.key))

        assertTrue(preferences.showNsfwSources().get())
        assertTrue(
            viewModel.state.value.browse
                .isOn(SettingsBrowseToggle.SHOW_NSFW),
        )
    }

    @Test
    fun `the location reads as a path, follows the preference and has no restore`() {
        preferences.downloadsDirectory().set(
            "content://com.android.externalstorage.documents/tree/primary%3ATachiyomiJ2K%2Fdownloads",
        )
        val viewModel = viewModel()

        assertEquals("primary:TachiyomiJ2K/downloads", viewModel.state.value.downloads.location)
        assertFalse(SettingsDownloadItems.location.key in viewModel.state.value.modifiedKeys)
        assertTrue(SettingsDownloadItems.location.key in SettingsItems.actionKeys)

        preferences.downloadsDirectory().set("file:///storage/emulated/0/Tachi/downloads")
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals("/storage/emulated/0/Tachi/downloads", viewModel.state.value.downloads.location)
    }

    @Test
    fun `download and browse rows are indexed with their section and group`() {
        val resources = RuntimeEnvironment.getApplication().resources
        val index = settingsSearchIndex(resources)
        val cbz = index.search("CBZ").first()
        val nsfw = index.search("sources and extensions lists").first()

        assertEquals(SettingsSection.DOWNLOADS, cbz.section)
        assertEquals(SettingsDownloadItems.saveAsCbz.key, cbz.key)
        assertEquals(resources.getString(R.string.downloads), cbz.breadcrumb)
        assertEquals(SettingsSection.BROWSE, nsfw.section)
        assertEquals(
            resources.getString(
                R.string.search_breadcrumb,
                resources.getString(R.string.browse),
                resources.getString(R.string.nsfw_sources),
            ),
            nsfw.breadcrumb,
        )
        assertTrue(index.any { entry -> entry.section == SettingsSection.DOWNLOADS && entry.key == null })
    }

    private fun viewModel() = SettingsViewModel(preferences, ShizukuInstallCheck { true })
}
