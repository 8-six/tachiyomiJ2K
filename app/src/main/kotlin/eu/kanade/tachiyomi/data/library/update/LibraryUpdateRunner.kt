package eu.kanade.tachiyomi.data.library.update

import android.util.Log
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.appwidget.UpdatesWidgetRefresher
import eu.kanade.tachiyomi.core.preferences.DEVICE_ONLY_ON_WIFI
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.download.DownloadNetworkStatus
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateEngine
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateReport
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateTarget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** One library update as the worker runs it: the engine, then the notifications and the download follow-ups. */
@Inject
@Suppress("LongParameterList") // Each parameter is a graph collaborator; a holder class would add nothing.
class LibraryUpdateRunner(
    private val engine: LibraryUpdateEngine,
    private val preferences: Preferences,
    private val notifier: LibraryUpdateNotifier,
    private val downloads: LibraryUpdateDownloads,
    private val runState: LibraryUpdateRunState,
    private val networkStatus: DownloadNetworkStatus,
    private val widgets: UpdatesWidgetRefresher,
    private val webhook: WebhookNotifier,
) {
    /** [onStart] runs once this run holds the lock, before the engine starts. */
    suspend fun run(
        request: LibraryUpdateRequest,
        onStart: suspend () -> Unit = {},
    ): LibraryUpdateOutcome {
        val isWifiRequired =
            request.isAutomatic && DEVICE_ONLY_ON_WIFI in preferences.libraryUpdateDeviceRestriction().get()

        if (isWifiRequired && !networkStatus.isAllowed(onlyOverWifi = true)) return LibraryUpdateOutcome.NOT_ALLOWED

        // A manual run waits for the one before it; an automatic one gives way.
        val report =
            runState.runExclusive(request = request, isWaiting = !request.isAutomatic) {
                onStart()
                update(request)
            }

        return if (report == null) LibraryUpdateOutcome.BUSY else LibraryUpdateOutcome.DONE
    }

    private suspend fun update(request: LibraryUpdateRequest): LibraryUpdateReport {
        if (request.target == LibraryUpdateTarget.CHAPTERS) {
            preferences.libraryUpdateLastTimestamp().set(System.currentTimeMillis())
        }

        var isWarned = false
        val report =
            try {
                engine.run(request = request, settings = preferences.libraryUpdateSettings()) { progress ->
                    if (!isWarned && progress.largestMeteredQueue > SOURCE_QUEUE_WARNING) {
                        isWarned = true
                        notifier.warnLargeUpdate()
                    }

                    notifier.showProgress(progress)
                }
            } finally {
                notifier.dismissProgress()
            }

        // A cancelled run still reports and cleans up what finished, as J2K does.
        withContext(NonCancellable) {
            notifier.showNewChapters(report.newChapters)
            webhook.notifyNewChapters(report.newChapters)
            notifier.showFailures(report.failures)
            notifier.showSkipped(report.skippedWorks)
            followUpDownloads(report)
            refreshWidgets()
        }

        return report
    }

    // The chapters are already written: a download failure must not turn the run into a failed one.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun followUpDownloads(report: LibraryUpdateReport) {
        try {
            downloads.downloadNewChapters(report.newChapters)
            downloads.deleteRemovedChapters(report.removedChapterPaths)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w(TAG, "Cannot update the downloads after the library update", error)
        }
    }

    // The home screen widget shows the newest updates, as after a J2K update; it must not fail the run either.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun refreshWidgets() {
        try {
            widgets.refresh()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w(TAG, "Cannot refresh the updates widget", error)
        }
    }

    private companion object {
        const val TAG = "LibraryUpdate"

        // J2K's threshold of works from one source.
        const val SOURCE_QUEUE_WARNING = 60
    }
}
