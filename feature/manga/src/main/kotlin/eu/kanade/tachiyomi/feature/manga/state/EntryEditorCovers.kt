package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.CoverChange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

/** The editor's covers that a service still has to answer with. The last choice drops the one before. */
internal class EntryEditorCovers(
    private val metadata: EntryMetadata,
    private val scope: CoroutineScope,
    private val updateEdit: ((WorkEditState) -> WorkEditState) -> Unit,
) {
    // Leaving the page cancels [scope], but a cover that was saved must still arrive. So the loads run beside it and
    // end when it completes, which waits for a save in progress.
    private val loads = CoroutineScope(scope.coroutineContext.minusKey(Job) + SupervisorJob())

    private var load: Deferred<CoverChange>? = null

    // Shows the loaded cover in the sheet.
    private var shown: Job? = null

    init {
        scope.coroutineContext.job.invokeOnCompletion { loads.cancel() }
    }

    fun choose(url: String) {
        cancel()
        updateEdit { it.copy(isCoverLoading = true, loadingCoverUrl = url, coverProblem = null) }

        val started = loads.async { metadata.cover(url) }

        load = started
        shown =
            scope.launch {
                val change = started.await()

                updateEdit { edit ->
                    val loaded = edit.copy(isCoverLoading = false, loadingCoverUrl = null)

                    if (change is CoverChange.Replace) {
                        loaded.copy(cover = change, pickedCoverUrl = url)
                    } else {
                        loaded.copy(coverProblem = CoverProblem.NOT_LOADED)
                    }
                }
            }
    }

    fun cancel() {
        shown?.cancel()
        load?.cancel()
        load = null
        updateEdit { it.copy(isCoverLoading = false, loadingCoverUrl = null) }
    }

    /** Leaves the cover still loading to a save, so editing again meanwhile does not cancel it. */
    fun handOver(): Deferred<CoverChange>? {
        val pending = load?.takeIf { it.isActive }

        shown?.cancel()
        load = null

        return pending
    }
}
