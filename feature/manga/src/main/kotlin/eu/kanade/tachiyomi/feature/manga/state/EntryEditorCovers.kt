package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.data.WorkCustomCover
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

/** The editor's cover: picked and framed, reset, or still on its way from a service. The last choice wins. */
internal class EntryEditorCovers(
    private val stores: EntryEditStores,
    private val scope: CoroutineScope,
    private val updateEdit: ((WorkEditState) -> WorkEditState) -> Unit,
) {
    // Leaving the page cancels [scope], but a cover that was saved must still arrive. So the loads run beside it and
    // end when it completes, which waits for a save in progress.
    private val loads = CoroutineScope(scope.coroutineContext.minusKey(Job) + SupervisorJob())

    private var load: Deferred<CoverChange>? = null

    // The cover of an earlier save that has not arrived yet.
    private var saving: Deferred<CoverChange>? = null

    // Shows the loaded cover in the sheet.
    private var shown: Job? = null

    init {
        scope.coroutineContext.job.invokeOnCompletion { loads.cancel() }
    }

    fun choose(url: String) {
        cancel()
        updateEdit { it.copy(isCoverLoading = true, loadingCoverUrl = url, coverProblem = null) }

        val started = loads.async { stores.metadata.cover(url) }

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

    /** Reads the picture at [uri], which the user then frames. */
    suspend fun pick(uri: String) {
        cancel()

        val file = stores.coverReader.read(uri)

        updateEdit { edit ->
            when (file) {
                is CoverFile.Read -> edit.copy(framing = file, coverProblem = null)
                CoverFile.TooLarge -> edit.copy(coverProblem = CoverProblem.TOO_LARGE)
                CoverFile.Unreadable -> edit.copy(coverProblem = CoverProblem.UNREADABLE)
            }
        }
    }

    fun onFrame(event: EntryEditEvent.Frame) {
        when (event) {
            is EntryEditEvent.CoverFramed -> useFramed(event.bytes)
            EntryEditEvent.CoverUsedWhole -> useWhole()
            EntryEditEvent.CoverFrameCancelled -> updateEdit { it.copy(framing = null) }
            EntryEditEvent.CoverNotRead -> updateEdit { it.copy(coverProblem = CoverProblem.NOT_LOADED) }
        }
    }

    private fun useFramed(bytes: ByteArray) {
        // The framed picture may be a service's that is still on its way.
        cancel()
        updateEdit { edit -> edit.withPicked(bytes) }
    }

    private fun useWhole() {
        updateEdit { edit -> edit.framing?.let { file -> edit.withPicked(file.bytes) } ?: edit }
    }

    fun reset() {
        cancel()
        updateEdit { it.withOwn(CoverChange.Remove) }
    }

    fun keepOwn() {
        cancel()
        updateEdit { it.withOwn(it.ownCover) }
    }

    fun cancel() {
        shown?.cancel()
        load?.cancel()
        load = null
        updateEdit { it.copy(isCoverLoading = false, loadingCoverUrl = null) }
    }

    /**
     * Leaves the cover still loading to a save, so editing again meanwhile does not cancel it. A save that brings its
     * own cover, now or once it loads, drops the one an earlier save waits for; a save of the fields alone keeps it.
     */
    fun handOver(isCoverChanged: Boolean): Deferred<CoverChange>? {
        val pending = load?.takeIf { it.isActive }

        shown?.cancel()
        load = null

        if (isCoverChanged || pending != null) {
            saving?.cancel()
            saving = pending
        }

        return pending
    }

    /** True until a later save replaces [cover]. */
    fun isAwaited(cover: Deferred<CoverChange>): Boolean = saving === cover
}

private fun WorkEditState.withPicked(bytes: ByteArray): WorkEditState =
    if (bytes.size > WorkCustomCover.MAX_BYTES) {
        copy(framing = null, coverProblem = CoverProblem.TOO_LARGE)
    } else {
        copy(framing = null).withOwn(CoverChange.Replace(bytes))
    }

private fun WorkEditState.withOwn(change: CoverChange): WorkEditState =
    copy(cover = change, ownCover = change, coverProblem = null, pickedCoverUrl = null)
