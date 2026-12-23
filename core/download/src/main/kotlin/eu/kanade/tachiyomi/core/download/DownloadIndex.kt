package eu.kanade.tachiyomi.core.download

class DownloadIndex {
    private val downloads = mutableMapOf<DownloadWorkKey, MutableSet<String>>()

    var isInitialized: Boolean = false
        private set

    fun isChapterDownloaded(
        target: DownloadTarget,
        storage: DownloadStorage,
        layout: DownloadLayout,
        skipCache: Boolean = false,
    ): Boolean {
        if (skipCache) {
            return layout.findChapterArtifact(target.work, target.chapter, storage) != null
        }

        val names = downloads[target.work.key]

        return names != null &&
            layout.validChapterDirNames(target.chapter).any { name ->
                val lowerName = name.lowercase()

                names.contains(lowerName) || names.contains("$lowerName.cbz")
            }
    }

    fun getDownloadCount(work: DownloadWork): Int {
        val names = downloads[work.key] ?: return 0

        return names.count { name -> !name.endsWith(DownloadLayout.TMP_SUFFIX) }
    }

    fun countOnDisk(
        work: DownloadWork,
        storage: DownloadStorage,
        layout: DownloadLayout,
    ): Int {
        val workDir = layout.workDir(work)

        return storage
            .list(workDir)
            .count { entry -> !entry.name.endsWith(DownloadLayout.TMP_SUFFIX) }
    }

    /**
     * Reads the chapters of [works] from the disk again. Two works of one source can have the same title, and so the
     * same folder; the last one of [works] gets it.
     */
    fun refresh(
        works: List<DownloadWork>,
        storage: DownloadStorage,
        layout: DownloadLayout,
    ) {
        val worksBySourceDir =
            works.groupBy { work ->
                layout
                    .sourceDir(work.source)
                    .name
                    .orEmpty()
                    .lowercase()
            }

        val sourceDirs = storage.list(layout.root).filter { entry -> entry.isDirectory }

        for (sourceDir in sourceDirs) {
            val sourceWorks = worksBySourceDir[sourceDir.name.lowercase()] ?: continue
            val workDirs = storage.list(layout.root.child(sourceDir.name)).filter { entry -> entry.isDirectory }
            val workByName =
                sourceWorks.associateBy { work ->
                    layout
                        .workDir(work)
                        .name
                        .orEmpty()
                        .lowercase()
                }

            val found = mutableMapOf<DownloadWorkKey, MutableSet<String>>()

            for (workDir in workDirs) {
                val work = workByName[workDir.name.lowercase()] ?: continue
                val names =
                    storage
                        .list(layout.root.child(sourceDir.name).child(workDir.name))
                        // Not substringBeforeLast: a half written "x.cbz_tmp" would read as the finished "x".
                        .mapTo(mutableSetOf()) { entry ->
                            entry.name.removeSuffix(DownloadLayout.CBZ_SUFFIX).lowercase()
                        }

                found[work.key] = names
            }

            for (work in sourceWorks) {
                if (work.key !in found) {
                    downloads.remove(work.key)
                }
            }

            downloads.putAll(found)
        }

        for (work in works) {
            if (sourceDirs.none { dir ->
                    dir.name.equals(layout.sourceDir(work.source).name.orEmpty(), ignoreCase = true)
                }
            ) {
                downloads.remove(work.key)
            }
        }

        isInitialized = true
    }

    fun addChapter(
        work: DownloadWork,
        chapterDirName: String,
    ) {
        downloads.getOrPut(work.key) { mutableSetOf() }.add(chapterDirName.lowercase())
    }

    fun removeChapters(
        targets: List<DownloadTarget>,
        layout: DownloadLayout,
    ) {
        for (target in targets) {
            val names = downloads[target.work.key] ?: continue

            for (name in layout.validChapterDirNames(target.chapter)) {
                names.remove(name.lowercase())
                names.remove("$name${DownloadLayout.CBZ_SUFFIX}".lowercase())
            }
        }
    }

    fun removeFolders(
        names: List<String>,
        work: DownloadWork,
    ) {
        val stored = downloads[work.key] ?: return

        for (name in names) {
            stored.remove(name.lowercase())
        }
    }

    fun removeWork(work: DownloadWork) {
        downloads.remove(work.key)
    }

    fun snapshot(): Map<DownloadWorkKey, Set<String>> = downloads.mapValues { (_, names) -> names.toSet() }

    fun restore(snapshot: Map<DownloadWorkKey, Set<String>>) {
        downloads.clear()

        for ((work, names) in snapshot) {
            downloads[work] = names.mapTo(mutableSetOf()) { name -> name.lowercase() }
        }

        isInitialized = true
    }

    fun clear() {
        downloads.clear()
        isInitialized = false
    }
}
