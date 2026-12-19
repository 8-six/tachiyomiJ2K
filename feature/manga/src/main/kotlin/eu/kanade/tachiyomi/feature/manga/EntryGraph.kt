package eu.kanade.tachiyomi.feature.manga

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsViewModelFactory
import eu.kanade.tachiyomi.feature.manga.state.EntryViewModelFactory
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesViewModelFactory

@ContributesTo(AppScope::class)
interface EntryGraph {
    val entryViewModelFactory: EntryViewModelFactory
    val entrySuggestionsViewModelFactory: EntrySuggestionsViewModelFactory
    val mergedSourcesViewModelFactory: MergedSourcesViewModelFactory
}
