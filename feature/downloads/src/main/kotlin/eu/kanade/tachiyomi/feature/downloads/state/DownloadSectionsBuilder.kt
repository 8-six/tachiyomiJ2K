package eu.kanade.tachiyomi.feature.downloads.state

/** Splits the queue into the screen sections, each grouped by work in the order the queue first reaches it. */
object DownloadSectionsBuilder {
    fun build(items: List<DownloadItem>): List<DownloadSection> {
        val byKind = items.groupBy { item -> item.status.section() }

        return DownloadSectionKind.entries.mapNotNull { kind ->
            byKind[kind]?.let { sectionItems -> DownloadSection(kind = kind, groups = groups(sectionItems)) }
        }
    }

    private fun groups(items: List<DownloadItem>): List<DownloadWorkGroup> =
        items.groupBy { item -> item.key.group }.map { (key, chapters) ->
            val first = chapters.first()

            DownloadWorkGroup(key = key, title = first.workTitle, sourceName = first.sourceName, items = chapters)
        }

    private fun DownloadItemStatus.section(): DownloadSectionKind =
        when (this) {
            DownloadItemStatus.QUEUED -> DownloadSectionKind.QUEUED
            DownloadItemStatus.DOWNLOADING -> DownloadSectionKind.DOWNLOADING
            DownloadItemStatus.ERROR -> DownloadSectionKind.ERROR
            DownloadItemStatus.DOWNLOADED -> DownloadSectionKind.COMPLETED
        }
}
