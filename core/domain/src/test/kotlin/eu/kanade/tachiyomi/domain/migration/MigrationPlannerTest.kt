package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MigrationPlannerTest {
    @Test
    fun `chapters map by number across volume and title differences`() {
        val source =
            sourceWork(
                chapters =
                    listOf(
                        chapter(
                            path = "/s1",
                            title = "Vol. 1 Ch. 1",
                            order = 1,
                            position = 12,
                            isRead = true,
                            isBookmarked = true,
                        ),
                        chapter(path = "/s2", title = "Chapter 2", order = 2, position = 3),
                    ),
            )
        val destination =
            candidateWork(
                chapters =
                    listOf(
                        chapter(path = "/d1", title = "Capítulo 1", order = 10),
                        chapter(path = "/d2", title = "Vol. 5 Capítulo 2", order = 20),
                    ),
            )

        val plan = plan(source = source, destination = destination)

        assertEquals(listOf("/d1", "/d2"), plan.chapters.map { it.path })
        val first = plan.chapters[0]

        assertEquals(ReadingPosition.Page(12), first.position)
        assertTrue(first.isRead)
        assertTrue(first.isBookmarked)
        assertEquals(listOf("/s1"), first.sourcePaths)
        assertEquals(listOf("/s2"), plan.chapters[1].sourcePaths)
        assertEquals(3L, plan.chapters[1].position.index)
        assertEquals(10L, plan.chapters[0].sourceOrder)
    }

    @Test
    fun `titles without numbers match by normalized title`() {
        val source =
            sourceWork(
                chapters = listOf(chapter(path = "/s1", title = "Prólogo", order = 1, isRead = true)),
            )
        val destination = candidateWork(chapters = listOf(chapter(path = "/d1", title = "Prologo", order = 1)))

        val plan = plan(source = source, destination = destination)

        assertTrue(plan.chapters.single().isRead)
        assertEquals(listOf("/s1"), plan.chapters.single().sourcePaths)
        assertTrue(plan.unmatched.sourceChapters.isEmpty())
    }

    @Test
    fun `unmatched source chapters history and downloads are reported`() {
        val source =
            sourceWork(
                chapters =
                    listOf(
                        chapter(path = "/s1", title = "Chapter 1", order = 1),
                        chapter(path = "/s5", title = "Chapter 5", order = 2, position = 4),
                    ),
                history = listOf(MigrationReadHistory(chapterPath = "/s5", lastRead = 10, readDuration = 20)),
                downloadedChapterPaths = setOf("/s1", "/s5"),
            )
        val destination = candidateWork(chapters = listOf(chapter(path = "/d1", title = "Chapter 1", order = 1)))

        val plan = plan(source = source, destination = destination)

        assertEquals(listOf("/s5"), plan.unmatched.sourceChapters)
        assertEquals(listOf("/s5"), plan.unmatched.history.map { it.chapterPath })
        assertEquals(listOf("/s5"), plan.unmatched.downloads)
        assertEquals(
            listOf(MigrationDownload(sourceChapterPath = "/s1", targetChapterPath = "/d1")),
            plan.downloads,
        )
    }

    @Test
    fun `a read chapter marks earlier destination chapters as read`() {
        val source =
            sourceWork(
                chapters =
                    listOf(
                        chapter(path = "/s10", title = "Chapter 10", order = 1, isRead = true),
                        chapter(path = "/s3", title = "Chapter 3", order = 2),
                    ),
            )
        val destination =
            candidateWork(
                chapters =
                    listOf(
                        chapter(path = "/d10", title = "Chapter 10", order = 1),
                        chapter(path = "/d5", title = "Chapter 5", order = 2),
                        chapter(path = "/d12", title = "Chapter 12", order = 3),
                    ),
            )

        val plan = plan(source = source, destination = destination)

        assertEquals(listOf(true, true, false), plan.chapters.map { it.isRead })
    }

    @Test
    fun `existing destination state is merged with max values and recorded as conflicts`() {
        val source =
            sourceWork(
                chapters = listOf(chapter(path = "/s1", title = "Chapter 1", order = 1, position = 4)),
                history = listOf(MigrationReadHistory(chapterPath = "/s1", lastRead = 100, readDuration = 80)),
            )
        val destination =
            candidateWork(
                chapters = listOf(chapter(path = "/d1", title = "Chapter 1", order = 1, position = 9, isRead = true)),
                history = listOf(MigrationReadHistory(chapterPath = "/d1", lastRead = 200, readDuration = 50)),
            )

        val plan = plan(source = source, destination = destination)

        val write = plan.chapters.single()

        assertTrue(write.isRead)
        assertEquals(9L, write.position.index)
        assertEquals(
            MigrationReadHistory(chapterPath = "/d1", lastRead = 200, readDuration = 80),
            plan.history.single(),
        )
        assertInstanceOf(MigrationConflict.ExistingChapterState::class.java, plan.conflicts[0])
        assertInstanceOf(MigrationConflict.ExistingHistory::class.java, plan.conflicts[1])
    }

    @Test
    fun `duplicate destination chapters and duplicate source numbers are conflicts`() {
        val duplicateDestination =
            candidateWork(
                chapters =
                    listOf(
                        chapter(path = "/d1a", title = "Chapter 1", order = 1),
                        chapter(path = "/d1b", title = "Capítulo 1", order = 2),
                    ),
            )
        val duplicateTitles =
            candidateWork(
                chapters =
                    listOf(
                        chapter(path = "/p1", title = "Prólogo", order = 1),
                        chapter(path = "/p2", title = "Prologo", order = 2),
                    ),
            )
        val source =
            sourceWork(
                chapters =
                    listOf(
                        chapter(path = "/s1", title = "Ch. 1", order = 1),
                        chapter(path = "/s2", title = "Chapter 1", order = 2, isBookmarked = true),
                        chapter(path = "/s3", title = "Prologue", order = 3),
                    ),
            )

        val sourcePlan = plan(source = source, destination = duplicateDestination)
        val titlePlan = plan(source = source, destination = duplicateTitles)
        val mergedPlan =
            plan(
                source =
                    sourceWork(
                        chapters =
                            listOf(
                                chapter(path = "/s1", title = "Ch. 1", order = 1, isRead = true),
                                chapter(path = "/s2", title = "Capítulo 1", order = 2, isBookmarked = true),
                            ),
                    ),
                destination = candidateWork(chapters = listOf(chapter(path = "/d1", title = "Chapter 1", order = 1))),
            )

        assertTrue(sourcePlan.conflicts.any { it is MigrationConflict.DuplicateChapterNumber })
        assertTrue(sourcePlan.unmatched.sourceChapters.containsAll(listOf("/s1", "/s2")))
        assertTrue(titlePlan.conflicts.any { it is MigrationConflict.DuplicateChapterTitle })
        assertTrue(mergedPlan.conflicts.any { it is MigrationConflict.DuplicateSourceChapterNumber })
        val merged = mergedPlan.chapters.single()

        assertEquals(listOf("/s1", "/s2"), merged.sourcePaths)
        assertTrue(merged.isRead)
        assertTrue(merged.isBookmarked)
    }

    @Test
    fun `categories tracking downloads and mode date are preserved`() {
        val source =
            sourceWork(
                dateAdded = 50,
                chapters = listOf(chapter(path = "/s1", title = "Chapter 1", order = 1)),
                categories = listOf("Ação", "Ação", " "),
                tracking = listOf(tracking(syncId = 1, lastChapterRead = 5f)),
                downloadedChapterPaths = setOf("/s1"),
            )
        val destination =
            candidateWork(
                chapters = listOf(chapter(path = "/d1", title = "Chapter 1", order = 1)),
                tracking =
                    listOf(
                        tracking(syncId = 1, lastChapterRead = 7f),
                        tracking(syncId = 2, lastChapterRead = 1f),
                    ),
            )

        val movePlan = plan(source = source, destination = destination, mode = MigrationMode.MOVE, now = 999)
        val copyPlan = plan(source = source, destination = destination, mode = MigrationMode.COPY, now = 999)

        assertEquals(listOf("Ação"), movePlan.categories)
        assertEquals(listOf(1 to 7f, 2 to 1f), movePlan.tracking.map { it.syncId to it.lastChapterRead })
        assertEquals(
            listOf(MigrationDownload(sourceChapterPath = "/s1", targetChapterPath = "/d1")),
            movePlan.downloads,
        )
        assertEquals(50L, movePlan.destinationDateAdded)
        assertEquals(999L, copyPlan.destinationDateAdded)
    }

    @Test
    fun `enhanced tracking rewrites the url for an accepted destination and drops unsupported ones`() {
        val source =
            sourceWork(
                chapters = listOf(chapter(path = "/s1", title = "Chapter 1", order = 1)),
                tracking =
                    listOf(
                        MigrationTracking(syncId = 1, libraryId = 10, mediaId = 20, trackingUrl = "/source"),
                        MigrationTracking(syncId = 2, libraryId = 10, mediaId = 21, trackingUrl = "/source"),
                        MigrationTracking(syncId = 3, libraryId = 10, mediaId = 22, trackingUrl = "/elsewhere"),
                    ),
            )
        val destination = candidateWork(chapters = listOf(chapter(path = "/d1", title = "Chapter 1", order = 1)))
        val accepting =
            MigrationEnhancedTracker { key -> key == WorkKey(1, "/source") || key == WorkKey(2, "/dest") }

        val sourceOnly = MigrationEnhancedTracker { key -> key == WorkKey(1, "/source") }

        val copied =
            assertInstanceOf(
                MigrationPlanningResult.Planned::class.java,
                MigrationPlanner.plan(
                    source = source,
                    destination = destination,
                    mode = MigrationMode.MOVE,
                    now = 1000,
                    enhancedTrackers = listOf(accepting),
                ),
            ).plan
        val dropped =
            assertInstanceOf(
                MigrationPlanningResult.Planned::class.java,
                MigrationPlanner.plan(
                    source = source,
                    destination = destination,
                    mode = MigrationMode.MOVE,
                    now = 1000,
                    enhancedTrackers = listOf(sourceOnly),
                ),
            ).plan

        assertEquals(
            listOf(1 to "/dest", 2 to "/dest", 3 to "/elsewhere"),
            copied.tracking.map { it.syncId to it.trackingUrl },
        )
        assertEquals(
            listOf(3 to "/elsewhere"),
            dropped.tracking.map { it.syncId to it.trackingUrl },
        )
    }

    @Test
    fun `destination tracking identity is kept over an enhanced source track`() {
        val source =
            sourceWork(
                chapters = listOf(chapter(path = "/s1", title = "Chapter 1", order = 1)),
                tracking =
                    listOf(
                        MigrationTracking(
                            syncId = 1,
                            libraryId = 10,
                            mediaId = 20,
                            trackingUrl = "/source",
                            lastChapterRead = 9f,
                        ),
                    ),
            )
        val destination =
            candidateWork(
                chapters = listOf(chapter(path = "/d1", title = "Chapter 1", order = 1)),
                tracking =
                    listOf(
                        MigrationTracking(
                            syncId = 1,
                            libraryId = 30,
                            mediaId = 40,
                            trackingUrl = "/dest-existing",
                            lastChapterRead = 2f,
                        ),
                    ),
            )
        val sourceOnly = MigrationEnhancedTracker { key -> key == WorkKey(1, "/source") }

        val plan =
            assertInstanceOf(
                MigrationPlanningResult.Planned::class.java,
                MigrationPlanner.plan(
                    source = source,
                    destination = destination,
                    mode = MigrationMode.MOVE,
                    now = 1000,
                    enhancedTrackers = listOf(sourceOnly),
                ),
            ).plan
        val track = plan.tracking.single()

        assertEquals(30L, track.libraryId)
        assertEquals("/dest-existing", track.trackingUrl)
        assertEquals(9f, track.lastChapterRead)
    }

    @Test
    fun `custom info and cover flag are copied into the plan`() {
        val custom = MigrationCustomInfo(title = "My title", genres = emptyList(), status = 2)
        val source =
            MigrationSource(
                work = Work(key = WorkKey(1, "/source"), title = "Obra", kind = MediaKind.MANGA, isFavorite = true),
                chapters = listOf(chapter(path = "/s1", title = "Chapter 1", order = 1)),
                customInfo = custom,
                hasCustomCover = true,
            )
        val destination = candidateWork(chapters = listOf(chapter(path = "/d1", title = "Chapter 1", order = 1)))

        val plan = plan(source = source, destination = destination)

        assertEquals(custom, plan.customInfo)
        assertTrue(plan.hasCustomCover)
    }

    @Test
    fun `another format or the same work is rejected`() {
        val source =
            sourceWork(chapters = listOf(chapter(path = "/s1", title = "Chapter 1", order = 1)))
        val novelCandidate =
            MigrationDestination(
                candidate = candidateOf(kind = MediaKind.NOVEL, path = "/dest"),
                chapters =
                    listOf(
                        chapter(
                            path = "/d1",
                            title = "Chapter 1",
                            order = 1,
                            kind = MediaKind.NOVEL,
                        ),
                    ),
            )

        val mismatch =
            MigrationPlanner.plan(
                source = source,
                destination = novelCandidate,
                mode = MigrationMode.MOVE,
                now = 1,
            )
        val sameWork =
            MigrationPlanner.plan(
                source = source,
                destination =
                    MigrationDestination(
                        candidate = candidateOf(kind = MediaKind.MANGA, path = "/source", sourceId = 1),
                    ),
                mode = MigrationMode.MOVE,
                now = 1,
            )

        val rejected = assertInstanceOf(MigrationPlanningResult.Rejected::class.java, mismatch)

        assertInstanceOf(MigrationPlanningResult.Rejection.FormatMismatch::class.java, rejected.reason)
        val sameRejected = assertInstanceOf(MigrationPlanningResult.Rejected::class.java, sameWork)

        assertInstanceOf(MigrationPlanningResult.Rejection.SameWork::class.java, sameRejected.reason)
    }

    private fun plan(
        source: MigrationSource,
        destination: MigrationDestination,
        mode: MigrationMode = MigrationMode.MOVE,
        now: Long = 1000,
    ): MigrationPlan =
        assertInstanceOf(
            MigrationPlanningResult.Planned::class.java,
            MigrationPlanner.plan(source = source, destination = destination, mode = mode, now = now),
        ).plan

    // Test fixture needs every MigrationSource field visible at the call site.
    @Suppress("LongParameterList")
    private fun sourceWork(
        chapters: List<Chapter>,
        dateAdded: Long = 0,
        categories: List<String> = emptyList(),
        history: List<MigrationReadHistory> = emptyList(),
        tracking: List<MigrationTracking> = emptyList(),
        downloadedChapterPaths: Set<String> = emptySet(),
    ): MigrationSource =
        MigrationSource(
            work = Work(key = WorkKey(1, "/source"), title = "Obra", kind = MediaKind.MANGA, isFavorite = true),
            author = "Ana",
            dateAdded = dateAdded,
            chapters = chapters,
            categories = categories,
            history = history,
            tracking = tracking,
            downloadedChapterPaths = downloadedChapterPaths,
        )

    private fun candidateWork(
        chapters: List<Chapter>,
        history: List<MigrationReadHistory> = emptyList(),
        tracking: List<MigrationTracking> = emptyList(),
    ): MigrationDestination =
        MigrationDestination(
            candidate = candidateOf(kind = MediaKind.MANGA, path = "/dest"),
            chapters = chapters,
            history = history,
            tracking = tracking,
        )

    private fun candidateOf(
        kind: MediaKind,
        path: String,
        sourceId: Long = 2,
    ): MigrationCandidate =
        MigrationCandidate(
            key = WorkKey(sourceId, path),
            title = "Obra",
            author = "Ana",
            kind = kind,
            chapterCount = 1,
        )

    // Test fixture needs every Chapter field visible at the call site.
    @Suppress("LongParameterList")
    private fun chapter(
        path: String,
        title: String,
        order: Long,
        position: Long = 0,
        isRead: Boolean = false,
        isBookmarked: Boolean = false,
        kind: MediaKind = MediaKind.MANGA,
    ): Chapter {
        val readingPosition =
            when (kind) {
                MediaKind.MANGA -> ReadingPosition.Page(position)
                MediaKind.NOVEL -> ReadingPosition.Text(position)
            }

        return Chapter(
            path = path,
            title = title,
            sourceOrder = order,
            position = readingPosition,
            isRead = isRead,
            isBookmarked = isBookmarked,
        )
    }

    private fun tracking(
        syncId: Int,
        lastChapterRead: Float,
    ): MigrationTracking =
        MigrationTracking(
            syncId = syncId,
            libraryId = 10,
            mediaId = 20,
            lastChapterRead = lastChapterRead,
        )
}
