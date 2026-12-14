package eu.kanade.tachiyomi.core.download

import java.io.IOException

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
    ): DownloadOutcome {
        val files = filesOf(content)

        return when {
            files == null -> DownloadOutcome.Failed("No pages to download")
            hasDuplicateNames(files) -> DownloadOutcome.Failed("Duplicate file names in chapter")
            !hasFreeSpace() -> DownloadOutcome.Failed("Not enough free space to download")
            else -> performDownload(target = target, files = files, load = load, isPaused = isPaused)
        }
    }

    private fun performDownload(
        target: DownloadTarget,
        files: List<RemoteFile>,
        load: RemoteFileLoader,
        isPaused: () -> Boolean,
    ): DownloadOutcome {
        val tempDir = layout.tempDir(target.work, target.chapter)
        val tempArchive = layout.tempArchive(target.work, target.chapter)

        storage.delete(tempDir)
        storage.delete(tempArchive)

        return try {
            storage.createDirectories(tempDir)
            val isWritten = writeFiles(files = files, tempDir = tempDir, load = load, isPaused = isPaused)

            if (!isWritten || isPaused()) {
                DownloadOutcome.Paused
            } else {
                DownloadOutcome.Downloaded(finalize(target = target, tempDir = tempDir, tempArchive = tempArchive))
            }
        } catch (error: IOException) {
            DownloadOutcome.Failed(error.message ?: "I/O error")
        } finally {
            storage.delete(tempDir)
            storage.delete(tempArchive)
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
                atomicWriter.write(target = tempDir.child(file.fileName), bytes = bytes)
            }

            index += 1
        }

        return !isPaused()
    }

    private fun finalize(
        target: DownloadTarget,
        tempDir: DownloadPath,
        tempArchive: DownloadPath,
    ): ChapterArtifact {
        val work = target.work
        val chapter = target.chapter
        val artifact =
            when (options.format) {
                DownloadFormat.DIRECTORY -> {
                    val directory = layout.chapterDir(work, chapter)

                    removeExistingArtifacts(work, chapter)
                    storage.move(from = tempDir, to = directory)
                    ChapterArtifact(path = directory, isArchive = false)
                }

                DownloadFormat.CBZ -> {
                    val entries = buildEntries(tempDir)
                    val archive = layout.chapterArchive(work, chapter)

                    storage.writeBytes(tempArchive, CbzArchive.encode(entries))
                    removeExistingArtifacts(work, chapter)
                    storage.move(from = tempArchive, to = archive)
                    ChapterArtifact(path = archive, isArchive = true)
                }
            }

        return artifact
    }

    private fun buildEntries(tempDir: DownloadPath): Map<String, ByteArray> {
        val entries = mutableMapOf<String, ByteArray>()

        for (entry in storage.list(tempDir)) {
            if (entry.isDirectory) continue
            val bytes =
                storage.readBytes(tempDir.child(entry.name))
                    ?: throw IOException("Temporary file disappeared: ${entry.name}")

            entries[entry.name] = bytes
        }

        return entries
    }

    private fun removeExistingArtifacts(
        work: DownloadWork,
        chapter: DownloadChapter,
    ) {
        val workDir = layout.workDir(work)

        for (name in layout.validChapterDirNames(chapter)) {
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
}
