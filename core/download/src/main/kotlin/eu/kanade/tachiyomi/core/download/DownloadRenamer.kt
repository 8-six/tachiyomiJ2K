package eu.kanade.tachiyomi.core.download

import java.io.IOException

/** Gives downloads the folder names their work or chapters have now, on the disk and in [index]. */
class DownloadRenamer(
    private val storage: DownloadStorage,
    private val layout: DownloadLayout,
    private val index: DownloadIndex,
) {
    /** What is already downloaded under the title of [destination] stays as it is. */
    @Throws(IOException::class)
    fun renameWork(
        source: DownloadWork,
        destination: DownloadWork,
    ) {
        val from = layout.workDir(source)
        val to = layout.workDir(destination)

        if (from == to || index.getDownloadCount(source) == 0 || !storage.exists(from)) return

        if (!storage.exists(to)) {
            storage.move(from = from, to = to)
        } else {
            for (entry in storage.list(from)) {
                val target = to.child(entry.name)

                if (!storage.exists(target)) storage.move(from = from.child(entry.name), to = target)
            }

            if (storage.list(from).isEmpty()) storage.delete(from)
        }
    }

    /** A chapter whose new name is taken waits for the one that holds it, as when a source renumbers its list. */
    @Throws(IOException::class)
    fun renameChapters(
        work: DownloadWork,
        chapters: List<DownloadChapterMove>,
    ) {
        if (index.getDownloadCount(work) == 0) return

        // Found before the first move: after it, a folder may have the old name of a chapter that was not downloaded.
        var pending = chapters.mapNotNull { move -> fileMove(work = work, move = move) }.distinctBy { it.artifact.path }

        do {
            val (ready, waiting) = pending.partition { move -> !storage.exists(move.target) }

            for (move in ready) {
                // Two chapters that got the same name cannot share it: the second keeps its old one.
                if (!storage.exists(move.target)) rename(work = work, move = move)
            }

            pending = waiting
        } while (ready.isNotEmpty() && pending.isNotEmpty())
    }

    private fun fileMove(
        work: DownloadWork,
        move: DownloadChapterMove,
    ): FileMove? {
        val name = layout.chapterDirName(move.destination)

        val artifact =
            layout.findChapterArtifact(work = work, chapter = move.source, storage = storage) ?: return null

        val fileName = if (artifact.isArchive) "$name${DownloadLayout.CBZ_SUFFIX}" else name
        val target = layout.workDir(work).child(fileName)

        return if (artifact.path == target) null else FileMove(artifact = artifact, target = target, name = name)
    }

    private fun rename(
        work: DownloadWork,
        move: FileMove,
    ) {
        val oldName = checkNotNull(move.artifact.path.name)

        storage.move(from = move.artifact.path, to = move.target)
        index.removeFolders(names = listOf(oldName, oldName.removeSuffix(DownloadLayout.CBZ_SUFFIX)), work = work)
        index.addChapter(work = work, chapterDirName = move.name)
    }

    private data class FileMove(
        val artifact: ChapterArtifact,
        val target: DownloadPath,
        val name: String,
    )
}
