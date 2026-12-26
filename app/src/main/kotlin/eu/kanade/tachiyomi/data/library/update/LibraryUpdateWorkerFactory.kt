package eu.kanade.tachiyomi.data.library.update

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.extension.SourcesReady

/** The runner is lazy: the WorkManager configuration builds this factory at startup, long before any update runs. */
@Inject
class LibraryUpdateWorkerFactory(
    private val runner: Lazy<LibraryUpdateRunner>,
    private val runState: LibraryUpdateRunState,
    private val notifier: LibraryUpdateNotifier,
    private val sourcesReady: SourcesReady,
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? =
        if (workerClassName == LibraryUpdateWorker::class.java.name) {
            LibraryUpdateWorker(
                context = appContext,
                params = workerParameters,
                runner = runner.value,
                runState = runState,
                notifier = notifier,
                sourcesReady = sourcesReady,
            )
        } else {
            null
        }
}
