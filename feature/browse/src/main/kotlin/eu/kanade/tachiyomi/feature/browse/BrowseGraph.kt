package eu.kanade.tachiyomi.feature.browse

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import eu.kanade.tachiyomi.feature.browse.state.BrowseViewModel
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchViewModelFactory
import eu.kanade.tachiyomi.feature.browse.state.LocalFoldersViewModel
import eu.kanade.tachiyomi.feature.browse.state.SourceCategorySettingsViewModel
import eu.kanade.tachiyomi.feature.browse.state.SourceSettingsViewModelFactory
import eu.kanade.tachiyomi.feature.browse.state.SourceViewModelFactory
import eu.kanade.tachiyomi.feature.browse.state.SourcesFilterViewModel

/** Merged into the app graph; the navigation entries read the ViewModels from it. */
@ContributesTo(AppScope::class)
interface BrowseGraph {
    val browseViewModel: BrowseViewModel
    val sourceCategorySettingsViewModel: SourceCategorySettingsViewModel
    val sourcesFilterViewModel: SourcesFilterViewModel
    val localFoldersViewModel: LocalFoldersViewModel
    val sourceSettingsViewModelFactory: SourceSettingsViewModelFactory
    val sourceViewModelFactory: SourceViewModelFactory
    val globalSearchViewModelFactory: GlobalSearchViewModelFactory
}
