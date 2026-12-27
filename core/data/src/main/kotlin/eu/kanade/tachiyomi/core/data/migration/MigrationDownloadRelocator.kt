package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationPlan

interface MigrationDownloadRelocator {
    suspend fun downloadedChapterPaths(work: WorkKey): Set<String>

    suspend fun relocate(plan: MigrationPlan): MigrationDownloadRelocation

    /** What [work] still has downloaded. */
    suspend fun remaining(work: WorkKey): MigrationRemainingDownloads = MigrationRemainingDownloads()
}
