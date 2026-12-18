package eu.kanade.tachiyomi.feature.manga.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences

@Inject
class EntrySuggestionsViewModelFactory(
    private val search: EntrySuggestionSearch,
    private val editing: LibraryEditingRepository,
    private val preferences: Preferences,
) {
    fun create(key: WorkKey): EntrySuggestionsViewModel =
        EntrySuggestionsViewModel(key = key, search = search, editing = editing, preferences = preferences)
}
