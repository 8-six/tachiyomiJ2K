package eu.kanade.tachiyomi.data.library.update

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import eu.kanade.tachiyomi.data.extension.SourcesReady
import kotlinx.coroutines.CancellationException

@Suppress("LongParameterList") // WorkManager's two and the collaborators of the update.
class LibraryUpdateWorker(
    context: Context,
    params: WorkerParameters,
    private val runner: LibraryUpdateRunner,
    private val runState: LibraryUpdateRunState,
    private val notifier: LibraryUpdateNotifier,
    private val sourcesReady: SourcesReady,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val request = inputData.toLibraryUpdateRequest(runState::keysOf) ?: return Result.success()

        sourcesReady.await()

        val outcome = runner.run(request = request, onStart = ::startForeground)

        // A busy run, or one that the system stops, comes back for its works.
        if (outcome != LibraryUpdateOutcome.BUSY) inputData.keysTicket()?.let(runState::releaseKeys)

        return when (outcome) {
            LibraryUpdateOutcome.DONE -> Result.success()
            LibraryUpdateOutcome.BUSY -> Result.retry()
            LibraryUpdateOutcome.NOT_ALLOWED -> Result.failure()
        }
    }

    override suspend fun getForegroundInfo(): ForegroundInfo = notifier.foregroundInfo()

    // Android 12 and later refuse a foreground service started from the background; the update then runs without one.
    private suspend fun startForeground() {
        try {
            setForeground(getForegroundInfo())
        } catch (error: CancellationException) {
            throw error
        } catch (error: IllegalStateException) {
            Log.w(TAG, "Cannot run the library update in the foreground", error)
        }
    }

    private companion object {
        const val TAG = "LibraryUpdate"
    }
}
