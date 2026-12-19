package eu.kanade.tachiyomi.feature.downloads.state

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Records every queue call; [snapshot] drives the screen. */
internal class FakeDownloadsQueue(
    initial: DownloadsSnapshot = DownloadsSnapshot(),
) : DownloadsQueue {
    val snapshot = MutableStateFlow(initial)
    val calls = mutableListOf<String>()
    var failure: Exception? = null
    var reordered: List<DownloadItemKey>? = null
    var canceled: List<DownloadItemKey>? = null
    var retried: List<DownloadItemKey>? = null

    override val snapshots: Flow<DownloadsSnapshot> = snapshot

    override suspend fun pause() = record("pause")

    override suspend fun resume() = record("resume")

    override suspend fun cancel(keys: List<DownloadItemKey>) {
        canceled = keys
        record("cancel")
    }

    override suspend fun cancelAll() = record("cancelAll")

    override suspend fun retry(keys: List<DownloadItemKey>) {
        retried = keys
        record("retry")
    }

    override suspend fun delete(key: DownloadItemKey) = record("delete ${key.chapterPath}")

    override suspend fun reorder(keys: List<DownloadItemKey>) {
        reordered = keys
        record("reorder")
    }

    override suspend fun clearCompleted() = record("clearCompleted")

    private fun record(call: String) {
        failure?.let { error -> throw error }
        calls.add(call)
    }
}
