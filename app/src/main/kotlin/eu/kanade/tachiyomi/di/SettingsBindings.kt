package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.data.settings.RepositorySettingsCategories
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryCategories

/** What the settings pages read from the library. */
@BindingContainer
@ContributesTo(AppScope::class)
object SettingsBindings {
    @Provides
    fun provideLibraryCategories(repository: CategoryRepository): SettingsLibraryCategories =
        RepositorySettingsCategories(repository)
}
