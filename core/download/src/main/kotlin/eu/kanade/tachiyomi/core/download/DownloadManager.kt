package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.logging.Level
import java.util.logging.Logger

// Queue operations and persistence share one state lock.
@Suppress("LargeClass", "LongParameterList", "TooManyFunctions")
class DownloadManager(
    private val storage: DownloadStorage,
    private val layout: DownloadLayout,
    private val indexStore: DownloadIndexStore,
    source: ChapterDownloadSource,
    private val persistence: DownloadQueuePersistence,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val concurrency: DownloadConcurrency = DownloadConcurrency(),
    options: DownloadOptions = DownloadOptions(),
    private val logError: (String, Throwable?) -> Unit = { message, error ->
        Logger.getLogger("TachiDownload").log(Level.WARNING, message, error)
    },
    private val networkAllowed: () -> Boolean = { true },
    private val concurrencyProvider: (() -> DownloadConcurrency)? = null,
    optionsProvider: (() -> DownloadOptions)? = null,
) {
    private val queue = DownloadQueue()
    private val downloader =
        Downloader(
            storage = storage,
            layout = layout,
            indexStore = indexStore,
            queue = queue,
            source = source,
            options = options,
            optionsProvider = optionsProvider,
        )
    private val indexedFiles = IndexedDownloadFiles(storage = storage, layout = layout)
    private val folderReader = DownloadFolderReader(storage = storage, layout = layout)
    private val mutex = Mutex()
    private val activeJobs = mutableMapOf<DownloadKey, Job>()
    private val _state = MutableStateFlow(DownloadQueueState())
    val state: StateFlow<DownloadQueueState> = _state.asStateFlow()
    private val restoredJob = scope.launch { restoreQueue() }

    suspend fun awaitRestored() {
        restoredJob.join()
    }

    suspend fun enqueue(targets: List<DownloadTarget>): List<DownloadTask> =
        withActionLock {
            val enqueued = withContext(ioDispatcher) { downloader.enqueue(targets) }

            if (enqueued.isNotEmpty()) {
                val starts = scheduleLocked()

                publishLocked()
                startJobs(starts)
                persistQueueLocked()
            }

            enqueued
        }

    suspend fun pause() {
        withActionLock {
            queue.pause()
            val active = activeJobs.values.toList()

            publishLocked()

            for (job in active) {
                job.cancel()
            }

            persistQueueLocked()
        }
    }

    suspend fun resume() {
        withActionLock {
            queue.resume()
            val starts = scheduleLocked()

            publishLocked()
            startJobs(starts)
            persistQueueLocked()
        }
    }

    /**
     * Re-evaluates [networkAllowed]. When the current network is blocked, active chapters return to the queue without
     * setting the user pause flag; when it is allowed again, queued chapters resume.
     */
    suspend fun refreshNetworkPolicy() {
        withActionLock {
            val before = DownloadQueueState(tasks = queue.tasks, isPaused = queue.isPaused)

            if (networkAllowed()) {
                val starts = scheduleLocked()
                val after = DownloadQueueState(tasks = queue.tasks, isPaused = queue.isPaused)

                if (after != before) {
                    publishLocked()
                    persistQueueLocked()
                }

                startJobs(starts)
            } else {
                queue.requeueDownloading()
                val active = activeJobs.values.toList()
                val after = DownloadQueueState(tasks = queue.tasks, isPaused = queue.isPaused)

                if (after != before) {
                    publishLocked()

                    for (job in active) {
                        job.cancel()
                    }

                    persistQueueLocked()
                }
            }
        }
    }

    suspend fun cancel(key: DownloadKey): Boolean =
        withActionLock {
            val task = queue.find(key)

            if (task == null || task.status == DownloadStatus.DOWNLOADED) {
                false
            } else {
                val canceledJob = activeJobs[key]

                queue.remove(key)
                val starts = scheduleLocked()

                publishLocked()
                canceledJob?.cancel()
                startJobs(starts)
                persistQueueLocked()
                true
            }
        }

    suspend fun retry(key: DownloadKey): Boolean =
        withActionLock {
            val isChanged = queue.retry(key)

            if (isChanged) {
                val starts = scheduleLocked()

                publishLocked()
                startJobs(starts)
                persistQueueLocked()
            }

            isChanged
        }

    suspend fun moveToFront(key: DownloadKey): Boolean =
        withActionLock {
            val isMoved = queue.moveToFront(key)

            if (isMoved) {
                publishLocked()
                persistQueueLocked()
            }

            isMoved
        }

    suspend fun moveToBack(key: DownloadKey): Boolean =
        withActionLock {
            val isMoved = queue.moveToBack(key)

            if (isMoved) {
                publishLocked()
                persistQueueLocked()
            }

            isMoved
        }

    /** Applies the order of [orderedKeys]; tasks it leaves out keep their relative order after them. */
    suspend fun reorder(orderedKeys: List<DownloadKey>) {
        withActionLock {
            val before = queue.tasks

            queue.reorder(orderedKeys)

            if (queue.tasks != before) {
                publishLocked()
                persistQueueLocked()
            }
        }
    }

    /** Cancels every chapter that is not downloaded yet, as J2K's "Cancel all". Completed chapters stay listed. */
    suspend fun cancelAll(): Int =
        withActionLock {
            val canceled = queue.tasks.filter { task -> task.status != DownloadStatus.DOWNLOADED }
            val jobs = canceled.mapNotNull { task -> activeJobs[task.key] }

            for (task in canceled) {
                queue.remove(task.key)
            }

            if (canceled.isNotEmpty()) {
                publishLocked()

                for (job in jobs) {
                    job.cancel()
                }

                persistQueueLocked()
            }

            canceled.size
        }

    /**
     * Deletes whole folders under the download root, such as a source or work folder picked on the storage screen.
     * Queued chapters inside them leave the queue, and indexed works whose folder is gone leave the index;
     * [resolveWork] names an indexed work, since the index keeps only its key. Returns the number of folders deleted.
     */
    suspend fun deleteFolders(
        folders: List<DownloadPath>,
        resolveWork: suspend (DownloadWorkKey) -> DownloadWork?,
    ): Int {
        val indexedKeys = withContext(ioDispatcher) { indexStore.withLockedIndex { index -> index.snapshot().keys } }
        val indexedWorks = indexedKeys.mapNotNull { key -> resolveWork(key) }
        val isDeleted = { work: DownloadWork -> folders.any { folder -> layout.workDir(work).isInside(folder) } }

        return withActionLock {
            val tasks = queue.tasks.filter { task -> isDeleted(task.target.work) }
            val jobs = tasks.mapNotNull { task -> activeJobs[task.key] }

            for (task in tasks) {
                queue.remove(task.key)
            }

            for (job in jobs) {
                job.cancel()
            }

            val deleted =
                withContext(ioDispatcher) {
                    val count = folders.count { folder -> storage.delete(folder) }

                    indexStore.withLockedIndex { index ->
                        val before = index.snapshot()

                        indexedWorks.filter(isDeleted).forEach(index::removeWork)

                        if (index.snapshot() != before) saveIndexLocked()
                    }

                    count
                }

            val starts = scheduleLocked()

            publishLocked()
            startJobs(starts)
            persistQueueLocked()
            deleted
        }
    }

    suspend fun remove(key: DownloadKey): Boolean =
        withActionLock {
            val task = queue.find(key)

            if (task == null) {
                false
            } else {
                val canceledJob = activeJobs[key]

                queue.remove(key)
                deleteIndexed(target = task.target)
                val starts = scheduleLocked()

                publishLocked()
                canceledJob?.cancel()
                startJobs(starts)
                persistQueueLocked()
                true
            }
        }

    /** [remove] for a chapter the queue may no longer hold, such as one downloaded before the last clear. */
    suspend fun deleteChapter(target: DownloadTarget) {
        if (!remove(target.key)) {
            withActionLock { deleteIndexed(target) }
        }
    }

    suspend fun removeWork(work: DownloadWork): Int =
        withActionLock {
            val tasks = queue.tasks.filter { task -> task.target.work.key == work.key }
            val canceledJobs = tasks.mapNotNull { task -> activeJobs[task.key] }

            for (task in tasks) {
                queue.remove(task.key)
            }

            val removedFiles =
                withContext(ioDispatcher) {
                    indexStore.withLockedIndex { index ->
                        val before = index.snapshot()
                        val removed = indexedFiles.deleteWork(index = index, work = work)

                        if (index.snapshot() != before) {
                            saveIndexLocked()
                        }

                        removed
                    }
                }

            val starts = scheduleLocked()

            publishLocked()

            for (job in canceledJobs) {
                job.cancel()
            }

            startJobs(starts)
            persistQueueLocked()
            removedFiles
        }

    suspend fun clearCompleted(): Int =
        withActionLock {
            val removed = queue.clearCompleted()

            if (removed > 0) {
                publishLocked()
                persistQueueLocked()
            }

            removed
        }

    /**
     * Deletes downloaded chapters from the index according to the J2K cleanup rules. Each [DownloadCleanupWork] must
     * list every chapter of the work so indexed directories with no chapter match are cleaned. Only paths present in
     * [DownloadIndex] are deleted; foreign files are kept.
     */
    suspend fun cleanDownloadedChapters(
        works: List<DownloadCleanupWork>,
        removeRead: Boolean,
        removeNonFavorites: Boolean,
    ): Int =
        withActionLock {
            withContext(ioDispatcher) {
                indexStore.withLockedIndex { index ->
                    val before = index.snapshot()
                    var count = 0

                    for (work in works) {
                        count +=
                            cleanWork(
                                index = index,
                                work = work,
                                removeRead = removeRead,
                                removeNonFavorites = removeNonFavorites,
                            )
                    }

                    if (index.snapshot() != before) {
                        saveIndexLocked()
                    }

                    count
                }
            }
        }

    /**
     * J2K's "Refresh the download cache": reads the folders of [works] again, for files that were added or deleted
     * outside the app. Returns how many chapters are there, or null when the download folder cannot be reached, which
     * leaves the index as it was. In another folder than the index was made of, [isOtherFolder], one that is not there
     * yet holds nothing. Nothing on the disk changes.
     */
    suspend fun refreshIndex(
        works: List<DownloadWork>,
        isOtherFolder: Boolean = false,
    ): Int? =
        withActionLock {
            var isQueueChanged = false
            val count =
                withContext(ioDispatcher) {
                    val before = indexStore.withLockedIndex { index -> index.snapshot() }
                    val found = folderReader.read(works = works, known = before, isOtherFolder = isOtherFolder)
                    val after = found?.snapshot()

                    if (after != null && after != before) {
                        indexStore.applySnapshotChanges(before = before, after = after, save = false)
                        saveIndexLocked()
                    }

                    if (found != null) {
                        isQueueChanged = reconcileCompletedTasksLocked(index = found, works = works)
                    }

                    found?.let { index -> works.sumOf(index::getDownloadCount) }
                }

            if (isQueueChanged) {
                publishLocked()
                persistQueueLocked()
            }

            count
        }

    /** Moves the downloads of [work] to the folder of its new [title]. */
    suspend fun renameWork(
        work: DownloadWork,
        title: String,
    ) {
        val renamed = work.copy(title = title)

        rename(work = work, retarget = { target -> target.copy(work = renamed) }) { renamer ->
            renamer.renameWork(source = work, destination = renamed)
        }
    }

    /** Gives the downloads of [work] the names their chapters have now. */
    suspend fun renameChapters(
        work: DownloadWork,
        chapters: List<DownloadChapterMove>,
    ) {
        val destinations = chapters.associate { move -> move.source.path to move.destination }
        val retarget = { target: DownloadTarget ->
            target.copy(chapter = destinations[target.chapter.path] ?: target.chapter)
        }

        rename(work = work, retarget = retarget) { renamer -> renamer.renameChapters(work = work, chapters = chapters) }
    }

    // The queue follows too: a downloaded chapter not found under its old name on the next start leaves the index.
    private suspend fun rename(
        work: DownloadWork,
        retarget: (DownloadTarget) -> DownloadTarget,
        moveFiles: (DownloadRenamer) -> Unit,
    ) {
        withActionLock {
            var isQueueChanged = false

            for (task in queue.tasks.filter { queued -> queued.target.work.key == work.key }) {
                if (queue.retarget(key = task.key, target = retarget(task.target))) {
                    activeJobs[task.key]?.cancel()
                    isQueueChanged = true
                }
            }

            withContext(ioDispatcher) { renameFiles(moveFiles) }

            if (isQueueChanged) {
                publishLocked()
                persistQueueLocked()
            }
        }
    }

    // On a copy of the index: moving files in a picked folder is slow and the library reads the index meanwhile.
    private fun renameFiles(moveFiles: (DownloadRenamer) -> Unit) {
        val before = indexStore.withLockedIndex { index -> index.snapshot() }
        val working = DownloadIndex().apply { restore(before) }

        try {
            moveFiles(DownloadRenamer(storage = storage, layout = layout, index = working))
        } catch (error: IOException) {
            logError("Cannot rename the downloads", error)
        }

        val after = working.snapshot()

        if (after != before) {
            indexStore.applySnapshotChanges(before = before, after = after, save = false)
            saveIndexLocked()
        }
    }

    /** Queues again what failed on the download folder, once it answers. Returns how many chapters it did. */
    suspend fun retryFolderFailures(): Int =
        withActionLock {
            val failed = queue.tasks.filter { task -> task.error == DownloadFailures.NO_FOLDER }
            val isBack = failed.isNotEmpty() && withContext(ioDispatcher) { storage.isReachable() }
            val retried = if (isBack) failed.count { task -> queue.retry(task.key) } else 0

            if (retried > 0) {
                val starts = scheduleLocked()

                publishLocked()
                startJobs(starts)
                persistQueueLocked()
            }

            retried
        }

    private suspend fun restoreQueue() {
        var starts = emptyList<Job>()

        mutex.withLock {
            val payload = loadQueuePayloadLocked()

            if (payload != null) {
                starts = applyQueuePayloadLocked(payload)
            }
        }

        startJobs(starts)
    }

    private suspend fun loadQueuePayloadLocked(): String? =
        try {
            withContext(ioDispatcher) { persistence.load() }
        } catch (error: IOException) {
            logError("Cannot read the download queue", error)
            null
        }

    private suspend fun applyQueuePayloadLocked(payload: String): List<Job> =
        when (val decoded = DownloadQueueCodec.decode(payload)) {
            is DownloadQueueDecodeResult.Decoded -> {
                applyDecodedQueueLocked(decoded)
            }

            is DownloadQueueDecodeResult.Corrupt -> {
                logError("Download queue file is corrupt: ${decoded.reason}", null)
                emptyList()
            }
        }

    private suspend fun applyDecodedQueueLocked(decoded: DownloadQueueDecodeResult.Decoded): List<Job> {
        val normalized =
            decoded.tasks.map { task ->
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

        val restored = reconcileRestoredTasks(normalized)

        queue.replaceAll(tasks = restored, isPaused = decoded.isPaused)
        val starts = scheduleLocked()

        publishLocked()

        if (restored != decoded.tasks || starts.isNotEmpty()) {
            persistQueueLocked()
        }

        return starts
    }

    private suspend fun reconcileRestoredTasks(tasks: List<DownloadTask>): List<DownloadTask> {
        val completed = tasks.filter { task -> task.status == DownloadStatus.DOWNLOADED }

        if (completed.isEmpty()) return tasks

        val works = completed.map { task -> task.target.work }.distinctBy { work -> work.key }
        val artifacts = withContext(ioDispatcher) { readWorkArtifacts(works = works) }
        val stale =
            if (artifacts == null) {
                emptyList()
            } else {
                completed.filterNot { task -> isArtifactPresent(task = task, artifacts = artifacts) }
            }

        if (stale.isNotEmpty()) {
            withContext(ioDispatcher) {
                indexStore.withLockedIndex { index ->
                    val before = index.snapshot()

                    index.removeChapters(targets = stale.map { task -> task.target }, layout = layout)

                    if (index.snapshot() != before) {
                        saveIndexLocked()
                    }
                }
            }
        }

        val staleKeys = stale.mapTo(mutableSetOf()) { task -> task.key }

        return tasks.filterNot { task -> task.key in staleKeys }
    }

    private fun readWorkArtifacts(works: List<DownloadWork>): Map<String, Set<String>>? {
        if (!storage.isReachable()) return null

        val artifacts = mutableMapOf<String, Set<String>>()

        for (work in works) {
            val dir = layout.workDir(work)

            if (dir.value !in artifacts) {
                artifacts[dir.value] =
                    storage
                        .list(dir)
                        .mapTo(mutableSetOf()) { entry -> entry.name.lowercase() }
            }
        }

        return artifacts
    }

    private fun isArtifactPresent(
        task: DownloadTask,
        artifacts: Map<String, Set<String>>,
    ): Boolean {
        val names = artifacts[layout.workDir(task.target.work).value].orEmpty()

        return layout.validChapterDirNames(task.target.chapter).any { name ->
            val lowerName = name.lowercase()

            lowerName in names || "$lowerName${DownloadLayout.CBZ_SUFFIX}" in names
        }
    }

    private fun reconcileCompletedTasksLocked(
        index: DownloadIndex,
        works: List<DownloadWork>,
    ): Boolean {
        val refreshed = works.mapTo(mutableSetOf()) { work -> work.key }
        val stale =
            queue.tasks.filter { task ->
                task.status == DownloadStatus.DOWNLOADED &&
                    task.target.work.key in refreshed &&
                    !index.isChapterDownloaded(target = task.target, storage = storage, layout = layout)
            }

        for (task in stale) {
            queue.remove(task.key)
        }

        return stale.isNotEmpty()
    }

    private fun scheduleLocked(): List<Job> {
        val activeSources = activeJobs.keys.mapTo(mutableSetOf()) { key -> key.sourceId }
        val availableSlots = currentConcurrency().maxConcurrentSources - activeSources.size
        val starts = mutableListOf<Job>()

        if (!queue.isPaused && networkAllowed() && availableSlots > 0) {
            for (task in queue.tasks) {
                if (starts.size >= availableSlots) break

                val sourceId = task.target.work.source.id
                val isCandidate =
                    task.status == DownloadStatus.QUEUED &&
                        task.key !in activeJobs &&
                        sourceId !in activeSources

                if (isCandidate && queue.mark(key = task.key, status = DownloadStatus.DOWNLOADING)) {
                    queue.updateProgress(key = task.key, progress = DownloadProgress())
                    val job = createDownloadJob(target = task.target)

                    activeJobs[task.key] = job
                    activeSources.add(sourceId)
                    starts.add(job)
                }
            }
        }

        return starts
    }

    private fun createDownloadJob(target: DownloadTarget): Job {
        val key = target.key
        val hasBodyStarted = AtomicBoolean(false)
        var job: Job? = null

        val createdJob =
            scope.launch(start = CoroutineStart.LAZY) {
                var outcome: DownloadOutcome? = null

                try {
                    hasBodyStarted.set(true)
                    withContext(ioDispatcher) {
                        outcome =
                            downloader.download(
                                target = target,
                                maxConcurrentPages = currentConcurrency().maxConcurrentPages,
                                onProgress = { progress -> updateProgress(key = key, progress = progress) },
                            )
                    }
                } finally {
                    val next =
                        withContext(NonCancellable) {
                            finishChapter(key = key, job = checkNotNull(job), outcome = outcome)
                        }

                    startJobs(next)
                }
            }

        job = createdJob
        createdJob.invokeOnCompletion {
            if (!hasBodyStarted.get()) {
                // A canceled job that never entered its body skips the finally above.
                scope.launch {
                    val next =
                        withContext(NonCancellable) {
                            finishChapter(key = key, job = createdJob, outcome = null)
                        }

                    startJobs(next)
                }
            }
        }

        return createdJob
    }

    private suspend fun updateProgress(
        key: DownloadKey,
        progress: DownloadProgress,
    ) {
        mutex.withLock {
            val task = queue.find(key)

            if (task != null && task.status == DownloadStatus.DOWNLOADING) {
                queue.updateProgress(key = key, progress = progress)
                publishLocked()
            }
        }
    }

    private suspend fun finishChapter(
        key: DownloadKey,
        job: Job,
        outcome: DownloadOutcome?,
    ): List<Job> =
        mutex.withLock {
            if (activeJobs[key] !== job) {
                emptyList()
            } else {
                val task = queue.find(key)

                applyOutcomeLocked(task = task, outcome = outcome)
                activeJobs.remove(key)
                val starts = scheduleLocked()

                publishLocked()
                persistQueueLocked()
                starts
            }
        }

    private suspend fun applyOutcomeLocked(
        task: DownloadTask?,
        outcome: DownloadOutcome?,
    ) {
        when (outcome) {
            is DownloadOutcome.Downloaded -> {
                applyDownloadedLocked(task = task, artifact = outcome.artifact)
            }

            is DownloadOutcome.Failed -> {
                if (task?.status == DownloadStatus.DOWNLOADING) {
                    queue.mark(key = task.key, status = DownloadStatus.ERROR, error = outcome.reason)
                }
            }

            DownloadOutcome.Paused -> {
                if (task?.status == DownloadStatus.DOWNLOADING) {
                    queue.mark(key = task.key, status = DownloadStatus.QUEUED)
                }
            }

            null -> {
                if (task?.status == DownloadStatus.DOWNLOADING && scope.isActive) {
                    queue.mark(key = task.key, status = DownloadStatus.ERROR, error = INTERRUPTED_ERROR)
                }
            }
        }
    }

    private suspend fun applyDownloadedLocked(
        task: DownloadTask?,
        artifact: ChapterArtifact,
    ) {
        if (task == null) {
            withContext(ioDispatcher) { storage.delete(artifact.path) }
        } else {
            val isArtifactPresent =
                withContext(ioDispatcher) {
                    // Not at the path of the artifact: a rename may have moved it.
                    val isPresent =
                        layout.findChapterArtifact(task.target.work, task.target.chapter, storage) != null

                    indexStore.withLockedIndex { index ->
                        val before = index.snapshot()

                        if (isPresent) {
                            index.addChapter(task.target.work, layout.chapterDirName(task.target.chapter))
                        } else {
                            index.removeChapters(listOf(task.target), layout)
                        }

                        if (isPresent || index.snapshot() != before) {
                            saveIndexLocked()
                        }
                    }

                    isPresent
                }

            if (isArtifactPresent) {
                queue.mark(key = task.key, status = DownloadStatus.DOWNLOADED)
            } else {
                queue.mark(key = task.key, status = DownloadStatus.ERROR, error = MISSING_ARTIFACT_ERROR)
            }
        }
    }

    private fun cleanWork(
        index: DownloadIndex,
        work: DownloadCleanupWork,
        removeRead: Boolean,
        removeNonFavorites: Boolean,
    ): Int {
        val indexedNames = index.snapshot()[work.work.key].orEmpty()

        if (indexedNames.isEmpty()) return 0

        return if (shouldRemoveWorkOnCleanup(isFavorite = work.isFavorite, removeNonFavorites = removeNonFavorites)) {
            indexedFiles.deleteWork(index = index, work = work.work)
        } else {
            cleanChapters(
                index = index,
                work = work,
                indexedNames = indexedNames,
                removeRead = removeRead,
            )
        }
    }

    private fun cleanChapters(
        index: DownloadIndex,
        work: DownloadCleanupWork,
        indexedNames: Set<String>,
        removeRead: Boolean,
    ): Int {
        var removed = 0
        val matchedNames = mutableSetOf<String>()

        for (entry in work.chapters) {
            for (name in layout.validChapterDirNames(entry.chapter)) {
                val lowerName = name.lowercase()

                matchedNames.add(lowerName)
                matchedNames.add("$lowerName${DownloadLayout.CBZ_SUFFIX}")
            }
        }

        val unmatched = indexedNames.filterNot { name -> name in matchedNames }.toSet()

        if (unmatched.isNotEmpty()) {
            removed += indexedFiles.deleteIndexedEntries(index = index, work = work.work, names = unmatched)
        }

        for (entry in work.chapters) {
            if (shouldRemoveChapterOnCleanup(isRead = entry.isRead, removeRead = removeRead)) {
                val target = DownloadTarget(work = work.work, chapter = entry.chapter)

                removed += indexedFiles.deleteChapter(index = index, target = target)
            }
        }

        return removed
    }

    private suspend fun deleteIndexed(target: DownloadTarget) {
        withContext(ioDispatcher) {
            indexStore.withLockedIndex { index ->
                val before = index.snapshot()

                indexedFiles.deleteChapter(index = index, target = target)

                if (index.snapshot() != before) {
                    saveIndexLocked()
                }
            }
        }
    }

    private suspend fun <T> withActionLock(block: suspend () -> T): T {
        awaitRestored()

        return mutex.withLock {
            currentCoroutineContext().ensureActive()

            withContext(NonCancellable) {
                block()
            }
        }
    }

    private suspend fun persistQueueLocked() {
        val payload = DownloadQueueCodec.encode(tasks = queue.tasks, isPaused = queue.isPaused)

        withContext(ioDispatcher) {
            try {
                persistence.save(payload)
            } catch (error: IOException) {
                logError("Cannot save the download queue", error)
            }
        }
    }

    private fun currentConcurrency(): DownloadConcurrency = concurrencyProvider?.invoke() ?: concurrency

    private fun saveIndexLocked() {
        try {
            indexStore.save()
        } catch (error: IOException) {
            logError("Cannot save the download index", error)
        }
    }

    private fun publishLocked() {
        _state.value = DownloadQueueState(tasks = queue.tasks, isPaused = queue.isPaused)
    }

    private fun startJobs(jobs: List<Job>) {
        for (job in jobs) {
            job.start()
        }
    }

    private companion object {
        const val INTERRUPTED_ERROR = "Download interrupted"
        const val MISSING_ARTIFACT_ERROR = "Downloaded file is missing"
    }
}
