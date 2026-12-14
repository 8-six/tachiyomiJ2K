package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class MigrationParityTest {
    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `migration preserves the same state for manga and novel`(kind: MediaKind) {
        val result =
            MigrationPlanner.plan(
                source = paritySource(kind),
                destination = parityDestination(kind),
                mode = MigrationMode.MOVE,
                now = 900,
            )
        val plan = assertInstanceOf(MigrationPlanningResult.Planned::class.java, result).plan

        assertEquals(kind, plan.destination.kind)
        assertEquals(listOf(true, false), plan.chapters.map { it.isRead })
        assertEquals(5L, plan.chapters[0].position.index)
        assertEquals(300L, plan.history.single().lastRead)
        assertEquals(listOf("Lidos"), plan.categories)
        assertEquals(1, plan.tracking.size)
        assertEquals(
            listOf(MigrationDownload(sourceChapterPath = "/s1", targetChapterPath = "/d1")),
            plan.downloads,
        )
        assertEquals(42L, plan.destinationDateAdded)
        val position = plan.chapters[0].position

        when (kind) {
            MediaKind.MANGA -> assertEquals(ReadingPosition.Page(5), position)
            MediaKind.NOVEL -> assertEquals(ReadingPosition.Text(5), position)
        }
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `migrating into the other format is rejected`(kind: MediaKind) {
        val other = otherKind(kind)
        val result =
            MigrationPlanner.plan(
                source = singleChapterSource(kind),
                destination = singleChapterDestination(other),
                mode = MigrationMode.MOVE,
                now = 1,
            )

        val rejected = assertInstanceOf(MigrationPlanningResult.Rejected::class.java, result)

        assertEquals(
            MigrationPlanningResult.Rejection.FormatMismatch(
                sourceKind = kind,
                destinationKind = other,
            ),
            rejected.reason,
        )
    }

    private fun paritySource(kind: MediaKind): MigrationSource =
        MigrationSource(
            work = Work(key = WorkKey(1, "/source"), title = "Obra", kind = kind, isFavorite = true),
            dateAdded = 42,
            chapters =
                listOf(
                    chapter(
                        path = "/s1",
                        title = "Chapter 1",
                        order = 1,
                        position = 5,
                        isRead = true,
                        isBookmarked = true,
                        kind = kind,
                    ),
                    chapter(
                        path = "/s2",
                        title = "Chapter 2",
                        order = 2,
                        position = 0,
                        isRead = false,
                        isBookmarked = false,
                        kind = kind,
                    ),
                ),
            categories = listOf("Lidos"),
            history = listOf(MigrationReadHistory(chapterPath = "/s1", lastRead = 300, readDuration = 60)),
            tracking =
                listOf(
                    MigrationTracking(
                        syncId = 1,
                        libraryId = 2,
                        mediaId = 3,
                        lastChapterRead = 1f,
                    ),
                ),
            downloadedChapterPaths = setOf("/s1"),
        )

    private fun parityDestination(kind: MediaKind): MigrationDestination =
        MigrationDestination(
            candidate =
                MigrationCandidate(
                    key = WorkKey(2, "/dest"),
                    title = "Obra",
                    author = "Ana",
                    kind = kind,
                    chapterCount = 2,
                ),
            chapters =
                listOf(
                    chapter(
                        path = "/d1",
                        title = "Capítulo 1",
                        order = 1,
                        position = 0,
                        isRead = false,
                        isBookmarked = false,
                        kind = kind,
                    ),
                    chapter(
                        path = "/d2",
                        title = "Capítulo 2",
                        order = 2,
                        position = 0,
                        isRead = false,
                        isBookmarked = false,
                        kind = kind,
                    ),
                ),
        )

    private fun singleChapterSource(kind: MediaKind): MigrationSource =
        MigrationSource(
            work = Work(key = WorkKey(1, "/source"), title = "Obra", kind = kind, isFavorite = true),
            chapters =
                listOf(
                    chapter(
                        path = "/s1",
                        title = "Chapter 1",
                        order = 1,
                        position = 0,
                        isRead = false,
                        isBookmarked = false,
                        kind = kind,
                    ),
                ),
        )

    private fun singleChapterDestination(kind: MediaKind): MigrationDestination =
        MigrationDestination(
            candidate =
                MigrationCandidate(
                    key = WorkKey(2, "/dest"),
                    title = "Obra",
                    author = null,
                    kind = kind,
                    chapterCount = 1,
                ),
            chapters =
                listOf(
                    chapter(
                        path = "/d1",
                        title = "Chapter 1",
                        order = 1,
                        position = 0,
                        isRead = false,
                        isBookmarked = false,
                        kind = kind,
                    ),
                ),
        )

    private fun otherKind(kind: MediaKind): MediaKind =
        when (kind) {
            MediaKind.MANGA -> MediaKind.NOVEL
            MediaKind.NOVEL -> MediaKind.MANGA
        }

    // Test fixture needs every Chapter field visible at the call site.
    @Suppress("LongParameterList")
    private fun chapter(
        path: String,
        title: String,
        order: Long,
        position: Long,
        isRead: Boolean,
        isBookmarked: Boolean,
        kind: MediaKind,
    ): Chapter =
        Chapter(
            path = path,
            title = title,
            sourceOrder = order,
            position =
                when (kind) {
                    MediaKind.MANGA -> ReadingPosition.Page(position)
                    MediaKind.NOVEL -> ReadingPosition.Text(position)
                },
            isRead = isRead,
            isBookmarked = isBookmarked,
        )
}
