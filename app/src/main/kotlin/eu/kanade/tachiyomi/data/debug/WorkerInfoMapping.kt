package eu.kanade.tachiyomi.data.debug

import androidx.work.WorkInfo
import eu.kanade.tachiyomi.data.backup.BackupWorker
import eu.kanade.tachiyomi.data.download.DownloadWorker
import eu.kanade.tachiyomi.data.library.update.LibraryUpdateWorker
import eu.kanade.tachiyomi.data.track.DelayedTrackingUpdateWorker
import eu.kanade.tachiyomi.data.updater.AppUpdateCheckWorker
import eu.kanade.tachiyomi.data.updater.AppUpdateDownloadWorker
import eu.kanade.tachiyomi.extension.update.ExtensionUpdateWorker
import eu.kanade.tachiyomi.feature.settings.state.WorkerInfo
import eu.kanade.tachiyomi.feature.settings.state.WorkerKind
import eu.kanade.tachiyomi.feature.settings.state.WorkerState

// WorkManager tags every request with its worker's class name, which names the job whatever tags the app added.
private val KINDS_BY_CLASS =
    mapOf(
        LibraryUpdateWorker::class.java.name to WorkerKind.LIBRARY_UPDATE,
        ExtensionUpdateWorker::class.java.name to WorkerKind.EXTENSION_UPDATES,
        BackupWorker::class.java.name to WorkerKind.BACKUP,
        AppUpdateCheckWorker::class.java.name to WorkerKind.APP_UPDATE_CHECK,
        AppUpdateDownloadWorker::class.java.name to WorkerKind.APP_UPDATE_DOWNLOAD,
        DownloadWorker::class.java.name to WorkerKind.DOWNLOADS,
        DelayedTrackingUpdateWorker::class.java.name to WorkerKind.TRACKING,
    )

/**
 * The jobs Worker info can start by hand while they are scheduled: the checks and the backup run alone, the library
 * update by its starter.
 */
internal val RUNNABLE_KINDS =
    setOf(WorkerKind.LIBRARY_UPDATE, WorkerKind.EXTENSION_UPDATES, WorkerKind.BACKUP, WorkerKind.APP_UPDATE_CHECK)

internal fun workerKind(tags: Set<String>): WorkerKind =
    tags.firstNotNullOfOrNull(KINDS_BY_CLASS::get) ?: WorkerKind.OTHER

internal fun WorkInfo.toWorkerInfo(): WorkerInfo {
    val kind = workerKind(tags)
    val workerState = state.toWorkerState()
    // WorkManager reports Long.MAX_VALUE for a work that has no next run.
    val nextRun =
        nextScheduleTimeMillis.takeIf { millis -> workerState == WorkerState.ENQUEUED && millis != Long.MAX_VALUE }

    return WorkerInfo(
        id = id.toString(),
        kind = kind,
        state = workerState,
        tags = tags.sorted(),
        nextRunMillis = nextRun,
        attempt = runAttemptCount + 1,
        isRunnable = kind in RUNNABLE_KINDS && workerState.isActive,
    )
}

private fun WorkInfo.State.toWorkerState(): WorkerState =
    when (this) {
        WorkInfo.State.ENQUEUED -> WorkerState.ENQUEUED
        WorkInfo.State.RUNNING -> WorkerState.RUNNING
        WorkInfo.State.SUCCEEDED -> WorkerState.SUCCEEDED
        WorkInfo.State.FAILED -> WorkerState.FAILED
        WorkInfo.State.BLOCKED -> WorkerState.BLOCKED
        WorkInfo.State.CANCELLED -> WorkerState.CANCELLED
    }
