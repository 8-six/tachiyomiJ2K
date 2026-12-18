package eu.kanade.tachiyomi.feature.settings.state

import kotlinx.coroutines.flow.Flow

/** The app's WorkManager works, as Worker info lists them, and the two actions it offers on one. */
interface WorkerInfoSource {
    fun workers(): Flow<List<WorkerInfo>>

    /** Starts the job of the work [id] once, now; false when that job cannot be started by hand. */
    suspend fun run(id: String): Boolean

    suspend fun cancel(id: String)
}
