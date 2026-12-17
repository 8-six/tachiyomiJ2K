package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import eu.kanade.tachiyomi.domain.migration.MigrationUnmatched

/** An empty plan between two works, for stores that do not read a library. */
internal object MigrationBatchPlans {
    fun plan(
        source: WorkKey,
        destination: WorkKey,
    ): MigrationPlan =
        MigrationPlan(
            source = Work(key = source, title = source.path, kind = MediaKind.MANGA, isFavorite = true),
            destination = Work(key = destination, title = destination.path, kind = MediaKind.MANGA, isFavorite = true),
            destinationAuthor = null,
            destinationDateAdded = 0L,
            mode = MigrationMode.MOVE,
            chapters = emptyList(),
            history = emptyList(),
            categories = emptyList(),
            tracking = emptyList(),
            downloads = emptyList(),
            unmatched =
                MigrationUnmatched(sourceChapters = emptyList(), history = emptyList(), downloads = emptyList()),
            conflicts = emptyList(),
        )
}
