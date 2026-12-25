package eu.kanade.tachiyomi.data.download

import android.util.Log
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.download.DownloadKey
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.download.DownloadPath
import eu.kanade.tachiyomi.core.download.DownloadStatus
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.DownloadTask
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.download.DownloadWorkKey
import eu.kanade.tachiyomi.core.download.hasPending
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * App-facing entry point for queue actions that also drive [DownloadWorker]. Queue screens may read [DownloadManager]
 * directly for state and ordering, but enqueue, retry, resume and removal go through here so WorkManager follows.
 */
@SingleIn(AppScope::class)
@Inject
@Suppress("TooManyFunctions") // One entry point per queue action that changes the scheduled work.
class DownloadCoordinator(
    private val manager: DownloadManager,
    private val scheduler: DownloadWorkScheduler,
    private val networkStatus: DownloadNetworkStatus,
    private val preferences: Preferences,
    private val notifier: DownloadNotifier,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    private val policyMutex = Mutex()
    private var isLastNetworkAllowed: Boolean? = null
    private val _waitingForWifi = MutableStateFlow(false)

    /** True while downloads are limited to Wi-Fi and there is none. */
    val waitingForWifi: StateFlow<Boolean> = _waitingForWifi.asStateFlow()

    fun start() {
        notifier.dismissProgress()
        readWifi()
        scope.launch {
            preferences
                .downloadOnlyOverWifi()
                .changes()
                .drop(1)
                .catch { error -> Log.w(TAG, "Cannot observe the Wi-Fi-only download preference", error) }
                .collect { onPreferencesChanged() }
        }

        networkStatus.observe {
            scope.launch { onNetworkChanged() }
        }

        scope.launch {
            manager.awaitRestored()
            // The folder was chosen again or its card is back: the failure it left would only mislead.
            manager.retryFolderFailures()
            scheduleIfPending()
        }
    }

    suspend fun enqueue(targets: List<DownloadTarget>): List<DownloadTask> =
        manager.enqueue(targets).also { enqueued ->
            if (enqueued.isNotEmpty()) {
                scheduleIfPending()

                if (isMassDownload()) notifier.warnMassDownload()
            }
        }

    suspend fun awaitRestored() {
        manager.awaitRestored()
    }

    suspend fun pause() {
        manager.pause()
        scheduler.cancel()

        if (manager.state.value.hasPending()) notifier.showPaused()
    }

    suspend fun resume() {
        manager.resume()
        notifier.dismissPaused()
        scheduleIfPending()
    }

    suspend fun retry(key: DownloadKey): Boolean =
        manager.retry(key).also { changed ->
            if (changed) scheduleIfPending()
        }

    suspend fun cancel(key: DownloadKey): Boolean =
        manager.cancel(key).also { changed ->
            if (changed) pruneSchedule()
        }

    suspend fun remove(key: DownloadKey): Boolean =
        manager.remove(key).also { changed ->
            if (changed) pruneSchedule()
        }

    suspend fun deleteChapter(target: DownloadTarget) {
        manager.deleteChapter(target)
        pruneSchedule()
    }

    suspend fun removeWork(work: DownloadWork): Int = manager.removeWork(work).also { pruneSchedule() }

    suspend fun clearCompleted(): Int = manager.clearCompleted()

    suspend fun cancelAll(): Int = manager.cancelAll().also { pruneSchedule() }

    suspend fun deleteFolders(
        folders: List<DownloadPath>,
        resolveWork: suspend (DownloadWorkKey) -> DownloadWork?,
    ): Int = manager.deleteFolders(folders = folders, resolveWork = resolveWork).also { pruneSchedule() }

    suspend fun onNetworkChanged() {
        policyMutex.withLock {
            readWifi()
            val isAllowed = networkAllowed()

            if (isAllowed == isLastNetworkAllowed) return

            isLastNetworkAllowed = isAllowed
            manager.refreshNetworkPolicy()
            val state = manager.state.value

            if (state.isPaused) {
                scheduler.cancel()
            } else if (state.hasPending() && isAllowed) {
                scheduler.enqueue()
            }
        }
    }

    internal suspend fun onPreferencesChanged() {
        policyMutex.withLock {
            readWifi()
            isLastNetworkAllowed = networkAllowed()
            manager.refreshNetworkPolicy()
            val state = manager.state.value

            if (state.isPaused || !state.hasPending()) {
                scheduler.cancel()
            } else {
                scheduler.replace()
            }
        }
    }

    private fun isMassDownload(): Boolean {
        val waiting =
            manager.state.value.tasks
                .filter { task -> task.status == DownloadStatus.QUEUED }

        val perSource = waiting.groupingBy { task -> task.target.work.source.id }.eachCount()

        return waiting.size > QUEUE_WARNING_SIZE || perSource.values.any { count -> count > SOURCE_WARNING_SIZE }
    }

    private fun readWifi() {
        _waitingForWifi.value =
            preferences.downloadOnlyOverWifi().get() && !networkStatus.isAllowed(onlyOverWifi = true)
    }

    private fun networkAllowed(): Boolean = networkStatus.isAllowed(preferences.downloadOnlyOverWifi().get())

    private fun scheduleIfPending() {
        val state = manager.state.value

        if (!state.isPaused && state.hasPending()) scheduler.enqueue()
    }

    private fun pruneSchedule() {
        if (manager.state.value.hasPending()) return

        scheduler.cancel()
        notifier.dismissPaused()
    }

    private companion object {
        const val TAG = "TachiDownload"
        const val QUEUE_WARNING_SIZE = 30
        const val SOURCE_WARNING_SIZE = 15
    }
}
