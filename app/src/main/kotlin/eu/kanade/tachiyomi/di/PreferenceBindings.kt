package eu.kanade.tachiyomi.di

import android.app.Application
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.download.hasPending
import eu.kanade.tachiyomi.core.preferences.PreferenceStore
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.extension.novel.NovelPluginManager
import eu.kanade.tachiyomi.ui.main.MainBadges
import eu.kanade.tachiyomi.ui.main.NavigationBadges
import eu.kanade.tachiyomi.ui.main.NovelAvailability
import eu.kanade.tachiyomi.ui.main.favoriteNovelAvailability
import eu.kanade.tachiyomi.ui.main.installedPluginAvailability
import eu.kanade.tachiyomi.ui.main.novelAvailabilityFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

@BindingContainer
@ContributesTo(AppScope::class)
object PreferenceBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun providePreferences(application: Application): Preferences = Preferences(application)

    @Provides
    @SingleIn(AppScope::class)
    fun providePreferenceStore(preferences: Preferences): PreferenceStore = preferences.store

    @Provides
    @SingleIn(AppScope::class)
    fun provideNovelAvailability(
        libraryRepository: LibraryRepository,
        novelPluginManager: NovelPluginManager,
    ): NovelAvailability =
        object : NovelAvailability {
            override val available: Flow<Boolean?> =
                novelAvailabilityFlow(
                    hasLibraryNovel = libraryRepository.favoriteNovelAvailability(),
                    hasInstalledPlugin = novelPluginManager.installedPluginAvailability(),
                )
        }

    @Provides
    @SingleIn(AppScope::class)
    fun provideNavigationBadges(
        preferences: Preferences,
        downloads: DownloadManager,
    ): NavigationBadges =
        NavigationBadges {
            val updates = preferences.extensionUpdatesCount().changes()
            val queue = downloads.state.map { state -> state.hasPending() }

            updates.combine(queue, ::MainBadges)
        }
}
