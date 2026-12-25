package eu.kanade.tachiyomi.core.download

/** Reads what the download folder holds, apart from the live index: a large folder takes seconds to read. */
internal class DownloadFolderReader(
    private val storage: DownloadStorage,
    private val layout: DownloadLayout,
) {
    /** The index of [works] in the folder, or null when it cannot be reached. */
    fun read(
        works: List<DownloadWork>,
        known: Map<DownloadWorkKey, Set<String>>,
        isOtherFolder: Boolean,
    ): DownloadIndex? {
        // A folder nothing was downloaded to yet may not exist; with known downloads, it is gone or unreadable.
        val isReadable =
            when {
                isOtherFolder -> storage.isReachable()
                known.isEmpty() -> true
                else -> storage.isReachable() && storage.isDirectory(layout.root)
            }

        return if (isReadable) {
            DownloadIndex().apply {
                restore(known)
                refresh(works = works, storage = storage, layout = layout)
            }
        } else {
            null
        }
    }
}
