package eu.kanade.tachiyomi.feature.downloads.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.logging.Level
import java.util.logging.Logger

/** J2K's download queue sheet as a screen: the queue by section and source, and the queue actions. */
@Inject
@Suppress("TooGenericExceptionCaught") // A failed queue action becomes a snackbar instead of a crash.
class DownloadsViewModel(
    private val queue: DownloadsQueue,
    private val preferences: Preferences,
) : ViewModel() {
    private val _state =
        MutableStateFlow(DownloadsUiState(isSwipeTutorialPending = !preferences.shownDownloadSwipeTutorial().get()))
    private val logger = Logger.getLogger(DownloadsViewModel::class.java.name)
    private var items: List<DownloadItem> = emptyList()
    private var loadJob: Job? = null

    val state: StateFlow<DownloadsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun onEvent(event: DownloadsEvent) {
        val before = _state.value

        _state.update { state -> state.reduce(event) }

        when (event) {
            DownloadsEvent.PauseToggled -> {
                act { if (before.isPaused) queue.resume() else queue.pause() }
            }

            is DownloadsEvent.QueueAction -> {
                act { run(event) }
            }

            is DownloadsEvent.OrderChange -> {
                reorder(orderFor(event))
            }

            DownloadsEvent.SwipeTutorialDismissed -> {
                preferences.shownDownloadSwipeTutorial().set(true)
            }

            DownloadsEvent.Reloaded -> {
                load()
            }

            DownloadsEvent.ActionFailureShown -> {}
        }
    }

    private suspend fun run(action: DownloadsEvent.QueueAction) {
        when (action) {
            DownloadsEvent.CancelAll -> {
                queue.cancelAll()
            }

            DownloadsEvent.ClearCompleted -> {
                queue.clearCompleted()
            }

            DownloadsEvent.RetryAll -> {
                queue.retry(items.filter { item -> item.status.isFailed() }.map { item -> item.key })
            }

            is DownloadsEvent.Cancel -> {
                queue.cancel(listOf(action.key))
            }

            is DownloadsEvent.Retry -> {
                queue.retry(listOf(action.key))
            }

            is DownloadsEvent.Delete -> {
                queue.delete(action.key)
            }

            is DownloadsEvent.WorkCanceled -> {
                queue
                    .cancel(keysOf(action.group) { status -> status.isPending() }.toList())
            }

            is DownloadsEvent.WorkRetried -> {
                queue.retry(keysOf(action.group) { status -> status.isFailed() }.toList())
            }
        }
    }

    private fun orderFor(change: DownloadsEvent.OrderChange): List<DownloadItemKey> =
        when (change) {
            is DownloadsEvent.Reorder -> DownloadQueueOrder.sortChapters(items, change.order)
            is DownloadsEvent.MoveToTop -> DownloadQueueOrder.moveToTopOfSource(items, change.key)
            is DownloadsEvent.MoveToBottom -> DownloadQueueOrder.moveToBottomOfSource(items, change.key)
            is DownloadsEvent.Rearranged -> DownloadQueueOrder.rearrange(items, change.keys)
            is DownloadsEvent.WorkMovedToTop -> DownloadQueueOrder.moveToTop(items, keysOf(change.group))
            is DownloadsEvent.WorkMovedToBottom -> DownloadQueueOrder.moveToBottom(items, keysOf(change.group))
        }

    private fun load() {
        loadJob?.cancel()
        loadJob =
            viewModelScope.launch {
                val snapshots =
                    queue.snapshots.catch { error ->
                        logger.log(Level.WARNING, "Cannot read the download queue", error)
                        _state.update { state -> state.copy(isLoading = false, isLoadFailed = true) }
                    }

                snapshots.collect { snapshot ->
                    items = snapshot.items
                    _state.update { state -> state.withSnapshot(snapshot) }
                }
            }
    }

    private fun keysOf(
        group: DownloadGroupKey,
        isIncluded: (DownloadItemStatus) -> Boolean = { true },
    ): Set<DownloadItemKey> =
        items
            .filter { item -> item.key.group == group && isIncluded(item.status) }
            .mapTo(LinkedHashSet()) { item -> item.key }

    private fun reorder(keys: List<DownloadItemKey>) {
        if (keys == items.map { item -> item.key }) return

        // Shown before the queue confirms it, so a dropped row does not jump back for a moment.
        val places = keys.withIndex().associate { (place, key) -> key to place }
        val ordered = items.sortedBy { item -> places[item.key] }

        _state.update { state -> state.copy(sections = DownloadSectionsBuilder.build(ordered)) }
        act { queue.reorder(keys) }
    }

    private fun DownloadItemStatus.isPending(): Boolean = this != DownloadItemStatus.DOWNLOADED

    private fun DownloadItemStatus.isFailed(): Boolean = this == DownloadItemStatus.ERROR

    private fun act(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                logger.log(Level.WARNING, "Download queue action failed", error)
                _state.update { state ->
                    state.copy(sections = DownloadSectionsBuilder.build(items), isActionFailed = true)
                }
            }
        }
    }
}
