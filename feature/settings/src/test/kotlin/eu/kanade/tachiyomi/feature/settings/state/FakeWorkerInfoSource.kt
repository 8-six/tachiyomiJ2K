package eu.kanade.tachiyomi.feature.settings.state

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull

/** Emits nothing until [emit], then records the ids it was asked to run or cancel. */
internal class FakeWorkerInfoSource : WorkerInfoSource {
    private val flow = MutableStateFlow<List<WorkerInfo>?>(null)

    val runs = mutableListOf<String>()
    val cancels = mutableListOf<String>()
    var isRunAccepted = true

    fun emit(workers: List<WorkerInfo>) {
        flow.value = workers
    }

    override fun workers(): Flow<List<WorkerInfo>> = flow.filterNotNull()

    override suspend fun run(id: String): Boolean {
        runs += id

        return isRunAccepted
    }

    override suspend fun cancel(id: String) {
        cancels += id
    }
}
