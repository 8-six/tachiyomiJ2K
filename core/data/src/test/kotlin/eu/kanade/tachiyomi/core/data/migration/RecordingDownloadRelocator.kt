package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationPlan

/** Reports every planned download as moved, so a batch report can count them. */
internal class RecordingDownloadRelocator(
    private val downloaded: Map<WorkKey, Set<String>>,
) : MigrationDownloadRelocator {
    val relocated = mutableListOf<MigrationPlan>()

    override suspend fun downloadedChapterPaths(work: WorkKey): Set<String> = downloaded[work].orEmpty()

    override suspend fun relocate(plan: MigrationPlan): MigrationDownloadRelocation {
        relocated += plan

        return MigrationDownloadRelocation(reassociated = plan.downloads.size)
    }
}
