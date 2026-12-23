package eu.kanade.tachiyomi.data.extension

import android.util.Log
import eu.kanade.tachiyomi.feature.extensions.state.InstallStep
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/** The installs under way. They run in [scope], so leaving the screen that started one does not stop it. */
internal class RunningInstalls(
    private val scope: CoroutineScope,
) {
    private data class Run(
        val steps: MutableSharedFlow<InstallStep?>,
        val job: Job,
    )

    private val runs = ConcurrentHashMap<String, Run>()

    val ids: Set<String> get() = runs.keys.toSet()

    /** The steps of the install of [id] from its start, running [install] when none is under way. */
    @Synchronized
    fun follow(
        id: String,
        install: () -> Flow<InstallStep>,
    ): Flow<InstallStep> {
        val run = runs[id] ?: start(id = id, install = install)

        // A null closes the run, however it ended.
        return run.steps.transformWhile { step ->
            if (step != null) emit(step)

            step != null
        }
    }

    // Forgotten at once, so installing again starts over instead of following the one that is stopping.
    @Synchronized
    fun cancel(id: String) {
        runs.remove(id)?.run { job.cancel() }
    }

    @Suppress("TooGenericExceptionCaught") // Any failure of an install ends it as an error, not as a crash.
    private fun start(
        id: String,
        install: () -> Flow<InstallStep>,
    ): Run {
        // The steps are few once repeats are dropped, so a late follower gets them all.
        val steps = MutableSharedFlow<InstallStep?>(replay = Int.MAX_VALUE)
        val job =
            scope.launch(start = CoroutineStart.LAZY) {
                try {
                    install().distinctUntilChanged().collect { step -> steps.emit(step) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("RunningInstalls", "Installing $id failed", e)
                    steps.emit(InstallStep.ERROR)
                }
            }

        val run = Run(steps = steps, job = job)

        runs[id] = run
        job.invokeOnCompletion {
            runs.remove(id, run)
            steps.tryEmit(null)
        }

        job.start()

        return run
    }
}
