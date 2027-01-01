package eu.kanade.tachiyomi.core.download

@Suppress("TooManyFunctions") // One command per queue operation used by DownloadManager and the UI.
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

    fun replaceAll(
        tasks: List<DownloadTask>,
        isPaused: Boolean,
    ) {
        entries.clear()
        entries.addAll(tasks)
        this.isPaused = isPaused
    }

    fun find(key: DownloadKey): DownloadTask? = entries.firstOrNull { task -> task.key == key }

    fun updateProgress(
        key: DownloadKey,
        progress: DownloadProgress,
    ): Boolean {
        val index = entries.indexOfFirst { task -> task.key == key }
        val task = entries.getOrNull(index) ?: return false

        entries[index] = task.copy(progress = progress)

        return true
    }

    /** A chapter that is downloading starts again, because its files go to the new [target]. */
    fun retarget(
        key: DownloadKey,
        target: DownloadTarget,
    ): Boolean {
        val index = entries.indexOfFirst { task -> task.key == key && task.target != target }

        if (index >= 0) {
            val task = entries[index]

            entries[index] =
                if (task.status == DownloadStatus.DOWNLOADING) {
                    DownloadTask(target = target)
                } else {
                    task.copy(target = target)
                }
        }

        return index >= 0
    }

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

        entries[index] =
            entries[index].copy(
                status = DownloadStatus.QUEUED,
                error = null,
                progress = DownloadProgress(),
            )

        return true
    }

    fun pause() {
        isPaused = true
        requeueDownloading()
    }

    fun requeueDownloading() {
        val updated =
            entries.map { task ->
                if (task.status == DownloadStatus.DOWNLOADING) {
                    task.copy(
                        status = DownloadStatus.QUEUED,
                        error = null,
                        progress = DownloadProgress(),
                    )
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

    fun moveToBack(key: DownloadKey): Boolean {
        val task = entries.firstOrNull { entry -> entry.key == key } ?: return false

        entries.remove(task)
        entries.add(task)

        return true
    }

    fun clearCompleted(): Int {
        val before = entries.size

        entries.removeAll { task -> task.status == DownloadStatus.DOWNLOADED }

        return before - entries.size
    }

    fun remove(key: DownloadKey): DownloadTask? {
        val index = entries.indexOfFirst { task -> task.key == key }

        return if (index < 0) null else entries.removeAt(index)
    }

    fun clear() {
        entries.clear()
    }
}
