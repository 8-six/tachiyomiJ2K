package eu.kanade.tachiyomi.data.debug

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkQuery
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.backup.BackupWorker
import eu.kanade.tachiyomi.data.updater.AppUpdateCheckWorker
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateStarter
import eu.kanade.tachiyomi.extension.update.ExtensionUpdateWorker
import eu.kanade.tachiyomi.feature.settings.state.WorkerInfo
import eu.kanade.tachiyomi.feature.settings.state.WorkerInfoSource
import eu.kanade.tachiyomi.feature.settings.state.WorkerKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * J2K's WorkerInfoPresenter over WorkManager: every work the app has, in any state, as it changes. Running a job by
 * hand queues one extra run beside its schedule; the library update goes through its starter, so it joins the queue
 * like a manual update.
 */
@Inject
@ContributesBinding(AppScope::class)
class AppWorkerInfoSource(
    private val application: Application,
    private val libraryUpdates: LibraryUpdateStarter,
) : WorkerInfoSource {
    private val workManager: WorkManager by lazy { WorkManager.getInstance(application) }

    override fun workers(): Flow<List<WorkerInfo>> =
        workManager
            .getWorkInfosFlow(WorkQuery.fromStates(WorkInfo.State.entries))
            .map { works -> works.map(WorkInfo::toWorkerInfo) }

    override suspend fun run(id: String): Boolean {
        val work = workManager.getWorkInfoByIdFlow(UUID.fromString(id)).first() ?: return false

        return when (workerKind(work.tags)) {
            WorkerKind.LIBRARY_UPDATE -> libraryUpdates.start(LibraryUpdateRequest())
            WorkerKind.EXTENSION_UPDATES -> runOnce(ExtensionUpdateWorker::class.java, NetworkType.CONNECTED)
            WorkerKind.BACKUP -> runOnce(BackupWorker::class.java, NetworkType.NOT_REQUIRED)
            WorkerKind.APP_UPDATE_CHECK -> runOnce(AppUpdateCheckWorker::class.java, NetworkType.CONNECTED)
            WorkerKind.APP_UPDATE_DOWNLOAD, WorkerKind.DOWNLOADS, WorkerKind.TRACKING, WorkerKind.OTHER -> false
        }
    }

    override suspend fun cancel(id: String) {
        workManager.cancelWorkById(UUID.fromString(id))
    }

    // One unique name per job, kept while one waits, so taps in a row queue a single extra run.
    private fun runOnce(
        worker: Class<out ListenableWorker>,
        network: NetworkType,
    ): Boolean {
        val request =
            OneTimeWorkRequest
                .Builder(worker)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(network).build())
                .build()

        workManager.enqueueUniqueWork("$RUN_NOW_PREFIX${worker.simpleName}", ExistingWorkPolicy.KEEP, request)

        return true
    }

    internal companion object {
        const val RUN_NOW_PREFIX = "debug_run_"
    }
}
