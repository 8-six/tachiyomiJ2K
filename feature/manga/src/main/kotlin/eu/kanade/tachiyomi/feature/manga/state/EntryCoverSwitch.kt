package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.data.WorkEditResult
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The full cover's strip over [state]: a cover picked there becomes the work's own at once, as [onSaved] hears. */
internal class EntryCoverSwitch(
    private val key: WorkKey,
    private val stores: EntryEditStores,
    private val state: MutableStateFlow<EntryUiState>,
    private val scope: CoroutineScope,
    private val onSaved: () -> Unit,
) {
    private var lookupJob: Job? = null

    // Counts the picks: a slow cover that arrives after a later pick is dropped.
    private var lastPick = 0

    fun onEvent(event: EntryCoverEvent) {
        when (event) {
            EntryCoverEvent.Opened -> lookUp()
            is EntryCoverEvent.Picked -> pick(url = event.url) { stores.metadata.cover(event.url) }
            EntryCoverEvent.Restored -> pick(url = null) { CoverChange.Remove }
        }
    }

    // Asked once per page, and again when the cover is opened anew after nothing came.
    private fun lookUp() {
        updateOffers { it.copy(problem = null) }

        if (lookupJob?.isActive == true ||
            state.value.coverOffers.covers
                .isNotEmpty()
        ) {
            return
        }

        lookupJob =
            scope.launch {
                val found = stores.metadata.lookup(key)

                updateOffers { it.copy(covers = found.covers.sortedBy(CoverSort.VOLUME)) }
            }
    }

    private fun pick(
        url: String?,
        load: suspend () -> CoverChange,
    ) {
        val turn = ++lastPick

        updateOffers { it.copy(loadingUrl = url, problem = null) }

        // Leaving the page right after the tap must not lose the pick.
        scope.launch {
            withContext(NonCancellable) {
                val change = load()

                if (turn == lastPick) store(url = url, change = change)
            }
        }
    }

    private suspend fun store(
        url: String?,
        change: CoverChange,
    ) {
        val result = if (change == CoverChange.Keep) null else stores.writes.withLock { write(change) }

        if (result == WorkEditResult.SAVED) onSaved()

        when (result) {
            WorkEditResult.SAVED -> updateOffers { it.copy(loadingUrl = null, pickedUrl = url) }
            WorkEditResult.COVER_TOO_LARGE -> fail(CoverProblem.TOO_LARGE)
            WorkEditResult.MISSING -> state.update { it.reduce(EntryEvent.Missing) }
            null -> fail(CoverProblem.NOT_LOADED)
        }
    }

    // Only the cover changes; the user's other edits are written back as they are.
    private suspend fun write(change: CoverChange): WorkEditResult {
        val info = stores.editing.custom.info(key = key, withCover = false) ?: WorkCustomInfo()

        return stores.editing.custom.edit(key = key, info = info, cover = change)
    }

    private fun fail(problem: CoverProblem) {
        updateOffers { it.copy(loadingUrl = null, problem = problem) }
    }

    private fun updateOffers(transform: (EntryCoverOffers) -> EntryCoverOffers) {
        state.update { it.copy(coverOffers = transform(it.coverOffers)) }
    }
}
