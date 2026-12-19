package eu.kanade.tachiyomi.feature.manga.state

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * The source searches of the last works opened, kept while the app runs, so the suggestions screen shows the row's
 * results without searching the source again.
 */
@SingleIn(AppScope::class)
@Inject
class EntrySourceSuggestionsCache {
    private val entries =
        object : LinkedHashMap<WorkKey, List<EntrySuggestion>>(MAX_WORKS, LOAD_FACTOR, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<WorkKey, List<EntrySuggestion>>): Boolean =
                size > MAX_WORKS
        }

    fun get(key: WorkKey): List<EntrySuggestion>? = synchronized(entries) { entries[key] }

    fun put(
        key: WorkKey,
        suggestions: List<EntrySuggestion>,
    ) {
        synchronized(entries) { entries[key] = suggestions }
    }

    private companion object {
        const val MAX_WORKS = 50
        const val LOAD_FACTOR = 0.75f
    }
}
