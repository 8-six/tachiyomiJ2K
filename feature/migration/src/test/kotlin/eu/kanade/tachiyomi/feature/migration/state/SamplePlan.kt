package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationChapterWrite
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import eu.kanade.tachiyomi.domain.migration.MigrationReadHistory
import eu.kanade.tachiyomi.domain.migration.MigrationUnmatched

internal fun samplePlan(
    mode: MigrationMode,
    source: WorkKey = WorkKey(1L, "/source"),
    destination: WorkKey = WorkKey(2L, "/dest"),
): MigrationPlan =
    MigrationPlan(
        source = Work(key = source, title = "Obra", kind = MediaKind.MANGA, isFavorite = true),
        destination = Work(key = destination, title = "Obra", kind = MediaKind.MANGA, isFavorite = true),
        destinationAuthor = "Ana",
        destinationDateAdded = 900L,
        mode = mode,
        chapters =
            listOf(
                MigrationChapterWrite(
                    path = "/d1",
                    title = "Chapter 1",
                    sourceOrder = 1L,
                    position = ReadingPosition.Page(5L),
                    isRead = true,
                    isBookmarked = false,
                    sourcePaths = listOf("/s1"),
                ),
            ),
        history = listOf(MigrationReadHistory(chapterPath = "/d1", lastRead = 300L, readDuration = 60L)),
        categories = listOf("Lidos"),
        tracking = emptyList(),
        downloads = emptyList(),
        unmatched = MigrationUnmatched(emptyList(), emptyList(), emptyList()),
        conflicts = emptyList(),
    )
