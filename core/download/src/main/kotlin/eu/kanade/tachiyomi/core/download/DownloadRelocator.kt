package eu.kanade.tachiyomi.core.download

import java.io.IOException

class DownloadRelocator(
    private val storage: DownloadStorage,
    private val layout: DownloadLayout,
    private val index: DownloadIndex,
) {
    private val atomicWriter = AtomicFileWriter(storage)

    fun downloadedChapterPaths(
        work: DownloadWork,
        chapters: List<DownloadChapter>,
    ): Set<String> =
        buildSet {
            for (chapter in chapters) {
                if (layout.findChapterArtifact(work, chapter, storage) != null) {
                    add(chapter.path)
                }
            }
        }

    fun relocate(
        source: DownloadWork,
        destination: DownloadWork,
        chapters: List<DownloadChapterMove>,
        keepSource: Boolean,
    ): DownloadRelocation {
        var reassociated = 0
        var existing = 0
        var missing = 0
        var failed = 0

        for (move in chapters) {
            val outcome =
                relocateChapter(
                    source = source,
                    destination = destination,
                    move = move,
                    keepSource = keepSource,
                )

            reassociated += outcome.reassociated
            existing += outcome.existing
            missing += outcome.missing
            failed += outcome.failed
        }

        return DownloadRelocation(
            reassociated = reassociated,
            existing = existing,
            missing = missing,
            failed = failed,
        )
    }

    private fun relocateChapter(
        source: DownloadWork,
        destination: DownloadWork,
        move: DownloadChapterMove,
        keepSource: Boolean,
    ): DownloadRelocation {
        val artifact =
            layout.findChapterArtifact(source, move.source, storage)
                ?: return DownloadRelocation(missing = 1)
        val target = targetPath(destination = destination, move = move, isArchive = artifact.isArchive)

        return when {
            storage.exists(target) -> {
                keepExisting(
                    source = source,
                    destination = destination,
                    move = move,
                    artifact = artifact,
                    keepSource = keepSource,
                )
            }

            artifact.path == target -> {
                reassociateInPlace(
                    source = source,
                    destination = destination,
                    move = move,
                    keepSource = keepSource,
                )
            }

            keepSource -> {
                copyChapter(destination = destination, move = move, artifact = artifact, target = target)
            }

            else -> {
                moveChapter(
                    source = source,
                    destination = destination,
                    move = move,
                    artifact = artifact,
                    target = target,
                )
            }
        }
    }

    private fun keepExisting(
        source: DownloadWork,
        destination: DownloadWork,
        move: DownloadChapterMove,
        artifact: ChapterArtifact,
        keepSource: Boolean,
    ): DownloadRelocation {
        index.addChapter(destination, layout.chapterDirName(move.destination))

        if (keepSource) {
            return DownloadRelocation(existing = 1)
        }

        index.removeChapters(listOf(DownloadTarget(source, move.source)), layout)
        val target = targetPath(destination = destination, move = move, isArchive = artifact.isArchive)
        val isDeleted = artifact.path == target || deletePath(artifact.path)

        return DownloadRelocation(existing = 1, failed = if (isDeleted) 0 else 1)
    }

    private fun reassociateInPlace(
        source: DownloadWork,
        destination: DownloadWork,
        move: DownloadChapterMove,
        keepSource: Boolean,
    ): DownloadRelocation {
        index.addChapter(destination, layout.chapterDirName(move.destination))

        if (!keepSource) {
            index.removeChapters(listOf(DownloadTarget(source, move.source)), layout)
        }

        return DownloadRelocation(reassociated = 1)
    }

    private fun copyChapter(
        destination: DownloadWork,
        move: DownloadChapterMove,
        artifact: ChapterArtifact,
        target: DownloadPath,
    ): DownloadRelocation {
        val isCopied =
            try {
                storage.createDirectories(layout.workDir(destination))

                if (artifact.isArchive) {
                    val bytes =
                        storage.readBytes(artifact.path)
                            ?: throw IOException("Missing source archive: ${artifact.path.value}")

                    atomicWriter.write(target = target, bytes = bytes)
                } else {
                    copyDirectory(source = artifact.path, target = target)
                }

                true
            } catch (_: IOException) {
                deletePath(target)
                false
            }

        if (!isCopied) {
            return DownloadRelocation(failed = 1)
        }

        index.addChapter(destination, layout.chapterDirName(move.destination))

        return DownloadRelocation(reassociated = 1)
    }

    private fun copyDirectory(
        source: DownloadPath,
        target: DownloadPath,
    ) {
        storage.createDirectories(target)

        for (entry in storage.list(source)) {
            val childSource = source.child(entry.name)
            val childTarget = target.child(entry.name)

            if (entry.isDirectory) {
                copyDirectory(source = childSource, target = childTarget)
            } else {
                val bytes =
                    storage.readBytes(childSource)
                        ?: throw IOException("Missing source file: ${childSource.value}")

                atomicWriter.write(target = childTarget, bytes = bytes)
            }
        }
    }

    private fun moveChapter(
        source: DownloadWork,
        destination: DownloadWork,
        move: DownloadChapterMove,
        artifact: ChapterArtifact,
        target: DownloadPath,
    ): DownloadRelocation {
        val isMoved =
            try {
                storage.createDirectories(layout.workDir(destination))
                storage.move(from = artifact.path, to = target)

                true
            } catch (_: IOException) {
                false
            }

        if (!isMoved) {
            return DownloadRelocation(failed = 1)
        }

        index.addChapter(destination, layout.chapterDirName(move.destination))
        index.removeChapters(listOf(DownloadTarget(source, move.source)), layout)

        return DownloadRelocation(reassociated = 1)
    }

    private fun targetPath(
        destination: DownloadWork,
        move: DownloadChapterMove,
        isArchive: Boolean,
    ): DownloadPath {
        val chapterName = layout.chapterDirName(move.destination)
        val targetName =
            if (isArchive) {
                "$chapterName${DownloadLayout.CBZ_SUFFIX}"
            } else {
                chapterName
            }

        return layout.workDir(destination).child(targetName)
    }

    private fun deletePath(path: DownloadPath): Boolean =
        try {
            storage.delete(path)
        } catch (_: IOException) {
            false
        }
}
