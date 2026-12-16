package eu.kanade.tachiyomi.core.download

internal class IndexedDownloadFiles(
    private val storage: DownloadStorage,
    private val layout: DownloadLayout,
) {
    fun deleteChapter(
        index: DownloadIndex,
        target: DownloadTarget,
    ): Int {
        val names = index.snapshot()[target.work.key] ?: return 0
        val validNames = layout.validChapterDirNames(target.chapter).map { name -> name.lowercase() }
        val matching =
            names.filterTo(mutableSetOf()) { name ->
                validNames.any { valid ->
                    name == valid || name == "$valid${DownloadLayout.CBZ_SUFFIX}"
                }
            }

        return if (matching.isEmpty()) {
            index.removeChapters(listOf(target), layout)
            0
        } else {
            val workDir = layout.workDir(target.work)
            val deleted = deleteEntries(workDir = workDir, indexedNames = matching)

            index.removeChapters(listOf(target), layout)
            removeEmptyWorkDir(target.work)
            deleted
        }
    }

    fun deleteWork(
        index: DownloadIndex,
        work: DownloadWork,
    ): Int {
        val names = index.snapshot()[work.key].orEmpty()

        if (names.isEmpty()) {
            index.removeWork(work)

            return 0
        }

        val deleted = deleteEntries(workDir = layout.workDir(work), indexedNames = names)

        index.removeWork(work)
        removeEmptyWorkDir(work)

        return deleted
    }

    fun deleteIndexedEntries(
        index: DownloadIndex,
        work: DownloadWork,
        names: Set<String>,
    ): Int {
        if (names.isEmpty()) return 0

        val lowerNames = names.mapTo(mutableSetOf()) { name -> name.lowercase() }
        val deleted = deleteEntries(workDir = layout.workDir(work), indexedNames = lowerNames)

        index.removeFolders(names = names.toList(), work = work)
        removeEmptyWorkDir(work)

        return deleted
    }

    private fun deleteEntries(
        workDir: DownloadPath,
        indexedNames: Set<String>,
    ): Int {
        var deleted = 0

        for (entry in storage.list(workDir)) {
            if (!matchesIndexedName(entry.name, indexedNames)) continue

            if (storage.delete(workDir.child(entry.name))) {
                deleted += 1
            }
        }

        return deleted
    }

    private fun matchesIndexedName(
        entryName: String,
        indexedNames: Set<String>,
    ): Boolean {
        val lowerName = entryName.lowercase()

        if (lowerName in indexedNames) return true

        val archiveBase = lowerName.removeSuffix(DownloadLayout.CBZ_SUFFIX)

        return archiveBase != lowerName && archiveBase in indexedNames
    }

    private fun removeEmptyWorkDir(work: DownloadWork) {
        val workDir = layout.workDir(work)

        if (storage.list(workDir).isEmpty()) {
            storage.delete(workDir)
        }
    }
}
