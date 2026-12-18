package eu.kanade.tachiyomi.feature.manga.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.BrowsedWork
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.logging.Level
import java.util.logging.Logger

/**
 * J2K's suggestions row: words of the work's title searched in its own source, one search at a time, at most
 * [MAX_SUGGESTION_SEARCHES] searches and [MAX_SUGGESTIONS] works. The search runs once per screen, when the row comes
 * on screen, and stops with the screen.
 */
class EntrySuggestionsViewModel(
    private val key: WorkKey,
    private val search: EntrySuggestionSearch,
    private val editing: LibraryEditingRepository,
    private val preferences: Preferences,
) : ViewModel() {
    private val _state = MutableStateFlow(EntrySuggestions())
    private val logger = Logger.getLogger(EntrySuggestionsViewModel::class.java.name)
    private var job: Job? = null

    val state: StateFlow<EntrySuggestions> = _state.asStateFlow()

    fun onEvent(event: EntrySuggestionsEvent) {
        when (event) {
            is EntrySuggestionsEvent.Shown -> {
                if (job == null) load(event.title)
            }

            is EntrySuggestionsEvent.Retried -> {
                if (job?.isActive != true) load(event.title)
            }

            is EntrySuggestionsEvent.Clicked -> {
                open(event.suggestion)
            }

            EntrySuggestionsEvent.EntryOpened -> {
                _state.update { it.copy(openedEntry = null) }
            }
        }
    }

    private fun load(title: String) {
        // J2K's setting: 0 never searches, 1 only on Wi-Fi, 2 on any network.
        val mode = preferences.mangaSuggestions().get()

        if (mode == MODE_NEVER || !search.isNetworkAllowed(isUnmeteredOnly = mode == MODE_UNMETERED)) return

        job =
            viewModelScope.launch {
                _state.update { it.copy(status = EntrySuggestions.Status.LOADING) }
                _state.update { it.withFound(find(title)) }
            }
    }

    // Null when searching failed before anything was found; empty when the source has nothing, or is local or missing.
    private suspend fun find(title: String): List<EntrySuggestion>? {
        val found = LinkedHashMap<WorkKey, EntrySuggestion>()
        val keywords = suggestionKeywords(title).iterator()
        var isStopped = false
        var isFailed = false

        while (!isStopped && keywords.hasNext() && found.size < MAX_SUGGESTIONS) {
            val result = searchOnce(keywords.next())
            val page = result.getOrNull()

            // J2K stops at the first failure: the source is likely limiting requests.
            isFailed = result.isFailure && found.isEmpty()
            isStopped = page == null
            page.orEmpty().filter { item -> item.key != key }.forEach { item -> found.putIfAbsent(item.key, item) }
        }

        return if (isFailed) null else found.values.take(MAX_SUGGESTIONS)
    }

    @Suppress("TooGenericExceptionCaught") // An extension can throw anything; the row only shows a retry.
    private suspend fun searchOnce(keyword: String): Result<List<EntrySuggestion>?> =
        try {
            Result.success(search.search(sourceId = key.sourceId, query = keyword))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            logger.log(Level.WARNING, "Suggestions search of ${key.sourceId} failed", error)
            Result.failure(error)
        }

    private fun open(suggestion: EntrySuggestion) {
        viewModelScope.launch {
            // Like a browse result, the work is stored before its details screen reads it.
            editing.storeBrowsedWorks(
                listOf(
                    BrowsedWork(
                        key = suggestion.key,
                        title = suggestion.title,
                        kind = suggestion.kind,
                        thumbnailUrl = suggestion.thumbnailUrl,
                    ),
                ),
            )
            _state.update { it.copy(openedEntry = suggestion.key) }
        }
    }

    private fun EntrySuggestions.withFound(found: List<EntrySuggestion>?): EntrySuggestions =
        when {
            found == null -> copy(status = EntrySuggestions.Status.FAILED, items = emptyList())
            found.isEmpty() -> copy(status = EntrySuggestions.Status.HIDDEN, items = emptyList())
            else -> copy(status = EntrySuggestions.Status.LOADED, items = found)
        }

    companion object {
        const val MAX_SUGGESTIONS = 30
        private const val MODE_NEVER = 0
        private const val MODE_UNMETERED = 1
    }
}
