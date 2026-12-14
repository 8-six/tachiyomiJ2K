package eu.kanade.tachiyomi.core.download

class DownloadQueue {
    private val entries = mutableListOf<DownloadTask>()

    val tasks: List<DownloadTask>
        get() = entries.toList()

    var isPaused: Boolean = false
        private set

    val hasQueued: Boolean
        get() = entries.any { task -> task.status == DownloadStatus.QUEUED }

    fun enqueue(targets: List<DownloadTarget>): List<DownloadTask> {
        val known = entries.mapTo(mutableSetOf()) { task -> task.key }
        val added =
            buildList {
                for (target in targets) {
                    if (known.add(target.key)) {
                        add(DownloadTask(target = target))
                    }
                }
            }

        entries.addAll(added)

        return added
    }

    fun find(key: DownloadKey): DownloadTask? = entries.firstOrNull { task -> task.key == key }

    fun nextQueued(): DownloadTask? {
        if (isPaused) return null

        return entries.firstOrNull { task -> task.status == DownloadStatus.QUEUED }
    }

    fun mark(
        key: DownloadKey,
        status: DownloadStatus,
        error: String? = null,
    ): Boolean {
        val index = entries.indexOfFirst { task -> task.key == key }
        val task = entries.getOrNull(index) ?: return false
        val isAllowed =
            when (status) {
                DownloadStatus.DOWNLOADING -> task.status == DownloadStatus.QUEUED
                DownloadStatus.QUEUED -> task.status != DownloadStatus.DOWNLOADED
                DownloadStatus.DOWNLOADED, DownloadStatus.ERROR -> true
            }

        return if (isAllowed) {
            entries[index] = task.copy(status = status, error = error)
            true
        } else {
            false
        }
    }

    fun retry(key: DownloadKey): Boolean {
        val index = entries.indexOfFirst { task -> task.key == key }

        if (index < 0 || entries[index].status != DownloadStatus.ERROR) return false

        entries[index] = entries[index].copy(status = DownloadStatus.QUEUED, error = null)

        return true
    }

    fun pause() {
        isPaused = true
        val updated =
            entries.map { task ->
                if (task.status == DownloadStatus.DOWNLOADING) {
                    task.copy(status = DownloadStatus.QUEUED, error = null)
                } else {
                    task
                }
            }

        entries.clear()
        entries.addAll(updated)
    }

    fun resume() {
        isPaused = false
    }

    fun reorder(orderedKeys: List<DownloadKey>) {
        val byKey = entries.associateBy { task -> task.key }
        val requested = orderedKeys.toSet()
        val reordered =
            orderedKeys.mapNotNull { key -> byKey[key] } +
                entries.filter { task -> task.key !in requested }

        entries.clear()
        entries.addAll(reordered)
    }

    fun moveToFront(key: DownloadKey): Boolean {
        val task = entries.firstOrNull { entry -> entry.key == key } ?: return false

        entries.remove(task)
        entries.add(0, task)

        return true
    }

    fun remove(key: DownloadKey): DownloadTask? {
        val index = entries.indexOfFirst { task -> task.key == key }

        return if (index < 0) null else entries.removeAt(index)
    }

    fun clear() {
        entries.clear()
    }
}
