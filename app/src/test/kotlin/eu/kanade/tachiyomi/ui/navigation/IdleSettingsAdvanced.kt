package eu.kanade.tachiyomi.ui.navigation

import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.settings.state.AdvancedDataCleaner
import eu.kanade.tachiyomi.feature.settings.state.ChapterCacheStore
import eu.kanade.tachiyomi.feature.settings.state.DownloadIndexRefresher
import eu.kanade.tachiyomi.feature.settings.state.DownloadedChaptersCleaner
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedViewModel

/** An Advanced settings ViewModel whose actions all succeed and touch nothing, for navigation tests. */
internal fun idleSettingsAdvancedViewModel(preferences: Preferences): SettingsAdvancedViewModel =
    SettingsAdvancedViewModel(
        preferences = preferences,
        webViewData = { true },
        chapterCache =
            object : ChapterCacheStore {
                override suspend fun size(): Long = 0L

                override suspend fun clear(): Int = 0
            },
        libraryRefresh = { true },
        crashLogs = { null },
        dataCleaner =
            object : AdvancedDataCleaner {
                override suspend fun clearCookies() = Unit

                override suspend fun clearCoverCache() = Unit
            },
        downloadedChapters = DownloadedChaptersCleaner { _, _ -> 0 },
        downloadIndex = DownloadIndexRefresher { 0 },
    )
