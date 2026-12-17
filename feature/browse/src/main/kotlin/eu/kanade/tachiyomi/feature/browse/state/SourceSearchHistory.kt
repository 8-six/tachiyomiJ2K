package eu.kanade.tachiyomi.feature.browse.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.browse.BrowseClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * J2K's browse search history (`browse_search_history`, the last 20 searches) and saved searches (`saved_searches`),
 * stored as J2K stores them. Recording follows `show_browse_search_history` and incognito mode.
 */
@Inject
class SourceSearchHistory(
    private val preferences: Preferences,
    private val clock: BrowseClock,
) {
    private val serializer = ListSerializer(SearchHistoryEntry.serializer())

    /**
     * The saved searches that show on [sourceId], then the recent searches that can run on it. Global search passes
     * null: every recent search can run there, filters included, and only the saved searches shown on all sources.
     */
    fun lists(sourceId: Long?): Flow<SourceSearchLists> =
        combine(
            flow = preferences.browseSearchHistory().changes(),
            flow2 = preferences.savedSearches().changes(),
            flow3 = preferences.showBrowseSearchHistory().changes(),
        ) { recent, saved, isShown ->
            SourceSearchLists(
                saved =
                    decode(saved)
                        .filter { entry -> entry.showOnAllSources || entry.sourceId == sourceId }
                        .sortedByDescending { entry -> entry.id },
                recent =
                    decode(recent)
                        .filter { entry -> sourceId == null || entry.filters.isEmpty() || entry.sourceId == sourceId }
                        .takeIf { isShown }
                        .orEmpty(),
            )
        }

    /**
     * Puts a search at the top of the history; the same query with the same filters moves up instead. [sourceId] is
     * null for a global search.
     */
    fun record(
        query: String,
        filters: List<SavedFilter>,
        sourceId: Long?,
    ) {
        val trimmed = query.trim()
        val isEmpty = trimmed.isBlank() && filters.isEmpty()

        if (!preferences.showBrowseSearchHistory().get() || isEmpty) return

        val entry = SearchHistoryEntry(id = clock.now(), query = trimmed, filters = filters, sourceId = sourceId)
        val history = preferences.browseSearchHistory()
        val others =
            read(history).filterNot { old -> old.query.equals(trimmed, ignoreCase = true) && old.filters == filters }

        write(history, (listOf(entry) + others).take(HISTORY_LIMIT))
    }

    fun remove(entry: SearchHistoryEntry) {
        val target = if (entry.name == null) preferences.browseSearchHistory() else preferences.savedSearches()

        write(target, read(target).filterNot { old -> old.id == entry.id })
    }

    fun clearRecent() {
        preferences.browseSearchHistory().delete()
    }

    /** Saves a named search; one with the same name on the same source is replaced. */
    fun save(
        draft: SearchHistoryEntry,
        name: String,
        isOnAllSources: Boolean,
    ) {
        val trimmed = name.trim()
        val saved = preferences.savedSearches()
        val entry = draft.copy(id = clock.now(), name = trimmed, showOnAllSources = isOnAllSources)
        val others =
            read(saved).filterNot { old ->
                old.sourceId == draft.sourceId && old.name.equals(trimmed, ignoreCase = true)
            }

        write(saved, others + entry)
    }

    private fun read(preference: Preference<String>): List<SearchHistoryEntry> = decode(preference.get())

    private fun write(
        preference: Preference<String>,
        entries: List<SearchHistoryEntry>,
    ) {
        preference.set(json.encodeToString(serializer, entries))
    }

    // A list J2K or a later version wrote in another shape is read as empty rather than failing the screen.
    private fun decode(raw: String): List<SearchHistoryEntry> =
        try {
            json.decodeFromString(serializer, raw)
        } catch (_: SerializationException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }

    private companion object {
        const val HISTORY_LIMIT = 20
        val json = Json { ignoreUnknownKeys = true }
    }
}
