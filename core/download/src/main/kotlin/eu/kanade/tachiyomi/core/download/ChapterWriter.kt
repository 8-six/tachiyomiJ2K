package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

@Suppress("TooManyFunctions") // Sync and concurrent write paths share validation, temporary paths and finalize.
class ChapterWriter(
    private val storage: DownloadStorage,
    private val layout: DownloadLayout,
    private val options: DownloadOptions = DownloadOptions(),
) {
    private val atomicWriter = AtomicFileWriter(storage)

    fun write(
        target: DownloadTarget,
        content: ChapterContentSource,
        load: RemoteFileLoader,
        isPaused: () -> Boolean = { false },
    ): DownloadOutcome =
        when (val prepared = prepare(content)) {
            is Prepared.Failed -> {
                prepared.outcome
            }

            is Prepared.Ready -> {
                performDownload(
                    target = target,
                    files = prepared.files,
                    load = load,
                    isPaused = isPaused,
                )
            }
        }

    private fun performDownload(
        target: DownloadTarget,
        files: List<RemoteFile>,
        load: RemoteFileLoader,
        isPaused: () -> Boolean,
    ): DownloadOutcome {
        val temporary = prepareTemporary(target)

        return try {
            storage.createDirectories(temporary.dir)
            val isWritten = writeFiles(files = files, tempDir = temporary.dir, load = load, isPaused = isPaused)

            if (!isWritten || isPaused()) {
                DownloadOutcome.Paused
            } else {
                DownloadOutcome.Downloaded(finalize(target = target, temp = temporary))
            }
        } catch (error: IOException) {
            failureFrom(error)
        } finally {
            cleanupTemporary(temporary)
        }
    }

    private fun writeFiles(
        files: List<RemoteFile>,
        tempDir: DownloadPath,
        load: RemoteFileLoader,
        isPaused: () -> Boolean,
    ): Boolean {
        var index = 0

        while (index < files.size && !isPaused()) {
            val file = files[index]
            val bytes = load.load(file.url)

            if (!isPaused()) {
                val filePath = tempDir.child(file.fileName)

                atomicWriter.write(target = filePath, bytes = bytes)
                splitTall(path = filePath, fileName = file.fileName)
            }

            index += 1
        }

        return !isPaused()
    }

    suspend fun writeConcurrent(
        target: DownloadTarget,
        content: ChapterContentSource,
        maxConcurrentPages: Int,
        load: suspend (String) -> ByteArray,
        onProgress: suspend (DownloadProgress) -> Unit = {},
    ): DownloadOutcome {
        require(maxConcurrentPages >= 1) { "maxConcurrentPages must be >= 1, was $maxConcurrentPages" }

        return when (val prepared = prepare(content)) {
            is Prepared.Failed -> {
                prepared.outcome
            }

            is Prepared.Ready -> {
                performConcurrentDownload(
                    target = target,
                    files = prepared.files,
                    load = load,
                    maxConcurrentPages = maxConcurrentPages,
                    onProgress = onProgress,
                )
            }
        }
    }

    private suspend fun performConcurrentDownload(
        target: DownloadTarget,
        files: List<RemoteFile>,
        load: suspend (String) -> ByteArray,
        maxConcurrentPages: Int,
        onProgress: suspend (DownloadProgress) -> Unit,
    ): DownloadOutcome {
        val temporary = prepareTemporary(target)
        var promoted: ChapterArtifact? = null
        var isCompleted = false

        return try {
            storage.createDirectories(temporary.dir)
            writeFilesConcurrently(
                files = files,
                tempDir = temporary.dir,
                load = load,
                maxConcurrentPages = maxConcurrentPages,
                onProgress = onProgress,
            )
            currentCoroutineContext().ensureActive()
            val artifact = finalize(target = target, temp = temporary)

            promoted = artifact
            currentCoroutineContext().ensureActive()
            isCompleted = true
            DownloadOutcome.Downloaded(artifact)
        } catch (error: IOException) {
            failureFrom(error)
        } finally {
            if (!isCompleted) {
                promoted?.let { artifact -> storage.delete(artifact.path) }
            }

            cleanupTemporary(temporary)
        }
    }

    private suspend fun writeFilesConcurrently(
        files: List<RemoteFile>,
        tempDir: DownloadPath,
        load: suspend (String) -> ByteArray,
        maxConcurrentPages: Int,
        onProgress: suspend (DownloadProgress) -> Unit,
    ) {
        val total = files.size
        val nextIndex = AtomicInteger(0)
        val downloaded = AtomicInteger(0)
        val progress = ProgressState()

        onProgress(DownloadProgress(downloadedFiles = 0, totalFiles = total))

        val workerCount = if (total < maxConcurrentPages) total else maxConcurrentPages
        val workers =
            coroutineScope {
                List(workerCount) {
                    async {
                        downloadWorker(
                            files = files,
                            tempDir = tempDir,
                            load = load,
                            nextIndex = nextIndex,
                            downloaded = downloaded,
                            total = total,
                            progress = progress,
                            onProgress = onProgress,
                        )
                    }
                }
            }

        // A loader CancellationException only cancels its deferred; awaiting rethrows it after the workers finish.
        workers.awaitAll()
    }

    @Suppress("LongParameterList") // Bounded worker shared by every page coroutine.
    private suspend fun downloadWorker(
        files: List<RemoteFile>,
        tempDir: DownloadPath,
        load: suspend (String) -> ByteArray,
        nextIndex: AtomicInteger,
        downloaded: AtomicInteger,
        total: Int,
        progress: ProgressState,
        onProgress: suspend (DownloadProgress) -> Unit,
    ) {
        while (true) {
            currentCoroutineContext().ensureActive()
            val index = nextIndex.getAndIncrement()

            if (index >= total) return

            val file = files[index]
            val bytes = loadWithRetry { load(file.url) }

            currentCoroutineContext().ensureActive()
            val filePath = tempDir.child(file.fileName)

            atomicWriter.write(target = filePath, bytes = bytes)
            splitTall(path = filePath, fileName = file.fileName)
            reportProgress(
                count = downloaded.incrementAndGet(),
                total = total,
                progress = progress,
                onProgress = onProgress,
            )
        }
    }

    private fun splitTall(
        path: DownloadPath,
        fileName: String,
    ) {
        val splitter = options.tallImageSplitter ?: return
        val baseName = fileName.substringBeforeLast('.')
        val isMangaPage = baseName.isNotEmpty() && baseName.all { character -> character.isDigit() }

        if (!isMangaPage) return

        splitter.split(path)
    }

    private suspend fun reportProgress(
        count: Int,
        total: Int,
        progress: ProgressState,
        onProgress: suspend (DownloadProgress) -> Unit,
    ) {
        progress.mutex.withLock {
            if (count > progress.reported) {
                progress.reported = count
                onProgress(DownloadProgress(downloadedFiles = count, totalFiles = total))
            }
        }
    }

    private fun finalize(
        target: DownloadTarget,
        temp: TempPaths,
    ): ChapterArtifact {
        val work = target.work
        val chapter = target.chapter
        val artifact =
            when (options.format) {
                DownloadFormat.DIRECTORY -> {
                    val directory = layout.chapterDir(work, chapter)

                    removeExistingArtifacts(work, chapter)
                    storage.move(from = temp.dir, to = directory)
                    ChapterArtifact(path = directory, isArchive = false)
                }

                DownloadFormat.CBZ -> {
                    val archive = layout.chapterArchive(work, chapter)

                    pack(temp)
                    removeExistingArtifacts(work, chapter)
                    storage.move(from = temp.archive, to = archive)
                    ChapterArtifact(path = archive, isArchive = true)
                }
            }

        return artifact
    }

    // The pages go into the archive one by one: a long chapter does not fit the memory.
    private fun pack(temp: TempPaths) {
        val names =
            storage
                .list(temp.dir)
                .filterNot { entry -> entry.isDirectory }
                .map { entry -> entry.name }

        storage.writeStream(temp.archive) { output ->
            CbzArchive.write(output = output, names = names) { name ->
                storage.readBytes(temp.dir.child(name)) ?: throw IOException("Temporary file disappeared: $name")
            }
        }
    }

    private fun prepare(content: ChapterContentSource): Prepared {
        val files = filesOf(content)

        return when {
            files == null -> Prepared.Failed(DownloadOutcome.Failed(DownloadFailures.NO_PAGES))
            hasDuplicateNames(files) -> Prepared.Failed(DownloadOutcome.Failed("Duplicate file names in chapter"))
            !storage.isReachable() -> Prepared.Failed(DownloadOutcome.Failed(DownloadFailures.NO_FOLDER))
            !hasFreeSpace() -> Prepared.Failed(DownloadOutcome.Failed(DownloadFailures.NO_SPACE))
            else -> Prepared.Ready(files)
        }
    }

    private fun prepareTemporary(target: DownloadTarget): TempPaths {
        val temporary =
            TempPaths(
                dir = layout.tempDir(target.work, target.chapter),
                archive = layout.tempArchive(target.work, target.chapter),
            )

        storage.delete(temporary.dir)
        storage.delete(temporary.archive)

        return temporary
    }

    private fun cleanupTemporary(temporary: TempPaths) {
        storage.delete(temporary.dir)
        storage.delete(temporary.archive)
    }

    private fun removeExistingArtifacts(
        work: DownloadWork,
        chapter: DownloadChapter,
    ) {
        val workDir = layout.workDir(work)

        for (name in layout.ownChapterDirNames(chapter)) {
            storage.delete(workDir.child(name))
            storage.delete(workDir.child("$name${DownloadLayout.CBZ_SUFFIX}"))
        }
    }

    private fun hasFreeSpace(): Boolean {
        val available = storage.availableBytes(layout.root) ?: return true

        return available >= options.minFreeBytes
    }

    private fun filesOf(content: ChapterContentSource): List<RemoteFile>? =
        when (content) {
            is ChapterContentSource.Manga -> content.pages.ifEmpty { null }
            is ChapterContentSource.Novel -> listOf(content.document) + content.resources
        }

    private fun hasDuplicateNames(files: List<RemoteFile>): Boolean {
        val names = mutableSetOf<String>()

        return files.any { file -> !names.add(file.fileName.lowercase()) }
    }

    private fun failureFrom(error: IOException): DownloadOutcome.Failed =
        DownloadOutcome.Failed(error.message ?: "I/O error")

    private sealed interface Prepared {
        data class Ready(
            val files: List<RemoteFile>,
        ) : Prepared

        data class Failed(
            val outcome: DownloadOutcome.Failed,
        ) : Prepared
    }

    private class ProgressState {
        val mutex = Mutex()
        var reported = 0
    }

    private data class TempPaths(
        val dir: DownloadPath,
        val archive: DownloadPath,
    )
}

// J2K retries a page three times, waiting 2, 4 and 8 seconds between attempts.
private suspend fun loadWithRetry(load: suspend () -> ByteArray): ByteArray {
    repeat(PAGE_RETRIES) { attempt ->
        try {
            return load()
        } catch (_: IOException) {
            delay(FIRST_RETRY_MILLIS shl attempt)
        }
    }

    return load()
}

private const val PAGE_RETRIES = 3
private const val FIRST_RETRY_MILLIS = 2_000L
