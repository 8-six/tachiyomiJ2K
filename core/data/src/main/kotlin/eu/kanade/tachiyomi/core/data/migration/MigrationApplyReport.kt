package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationDownload

data class MigrationApplyReport(
    val destination: WorkKey,
    val writtenChapters: Int,
    val writtenHistoryEntries: Int,
    val linkedCategories: Int,
    val writtenTracking: Int,
    val downloads: List<MigrationDownload>,
    val downloadRelocation: MigrationDownloadRelocation = MigrationDownloadRelocation(),
    /** What a moved work left behind. A copied one keeps its downloads, so this stays empty. */
    val remainingDownloads: MigrationRemainingDownloads = MigrationRemainingDownloads(),
)
