package eu.kanade.tachiyomi.core.download

/**
 * Sizes the work folders of the J2K layout (`Source/Work/Chapter`), largest first. It walks the whole tree, so call
 * it off the main thread. Loose files at the root or in a source folder are not listed, as in J2K's storage dialog.
 */
class DownloadUsageScanner(
    private val storage: DownloadStorage,
    private val layout: DownloadLayout,
) {
    fun scan(): List<DownloadFolderUsage> {
        val sources = storage.list(layout.root).filter { entry -> entry.isDirectory }
        val usage = sources.flatMap { source -> sourceUsage(source.name) }

        return usage.sortedByDescending { folder -> folder.bytes }
    }

    /** What the storage page lists as the total: the sum of the work folders, so loose files do not count. */
    fun totalBytes(): Long = scan().sumOf { folder -> folder.bytes }

    /** Sizes the downloaded ones of [chapters]. */
    fun chapters(
        work: DownloadWork,
        chapters: List<DownloadChapter>,
    ): DownloadChaptersUsage {
        val directory = layout.workDir(work)
        val artifacts =
            chapters.mapNotNull { chapter ->
                layout.findChapterArtifact(work = work, chapter = chapter, storage = storage)?.path
            }

        val bytes =
            storage.list(directory).sumOf { entry ->
                val path = directory.child(entry.name)

                when {
                    path !in artifacts -> 0L
                    entry.isDirectory -> sizeOf(path)
                    else -> entry.size
                }
            }

        return DownloadChaptersUsage(count = artifacts.size, bytes = bytes)
    }

    private fun sourceUsage(sourceName: String): List<DownloadFolderUsage> {
        val sourcePath = layout.root.child(sourceName)
        val works = storage.list(sourcePath).filter { entry -> entry.isDirectory }

        return works.map { work ->
            val path = sourcePath.child(work.name)

            DownloadFolderUsage(path = path, sourceName = sourceName, workName = work.name, bytes = sizeOf(path))
        }
    }

    private fun sizeOf(path: DownloadPath): Long =
        storage.list(path).sumOf { entry ->
            if (entry.isDirectory) sizeOf(path.child(entry.name)) else entry.size
        }
}
