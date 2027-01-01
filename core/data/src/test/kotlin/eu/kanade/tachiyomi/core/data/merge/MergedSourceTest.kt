package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.core.data.update.FakeLibraryTrackSync
import eu.kanade.tachiyomi.core.data.update.FakeUpdateSource
import eu.kanade.tachiyomi.core.data.update.LibraryUpdateCandidateReader
import eu.kanade.tachiyomi.core.data.update.LibraryUpdater
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.UpdateStrategy
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSettings
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MergedSourceTest {
    private val mergeKey = WorkKey(sourceId = MERGED_SOURCE_ID, path = "merged:1")
    private val memberA = WorkKey(sourceId = 2L, path = "/a")
    private val memberB = WorkKey(sourceId = 3L, path = "/b")

    @Test
    fun `a refresh fetches only members that take updates and writes members and merge`() =
        runTest {
            MergeFixture(StandardTestDispatcher(testScheduler)).use { fixture ->
                val source = FakeUpdateSource()
                val merged = MergedSource(fixture.database, source, StandardTestDispatcher(testScheduler))

                seed(fixture, isBUpdating = false)
                fixture.store(memberB, 2.0, 1.0)
                source.chapterLists[memberA] = listOf(MergeFixture.chapter(memberA, 1.0))

                val refresh = checkNotNull(merged.refresh(mergeKey, fetchedAt = 5L))
                val expected =
                    listOf(MergedChapterPath.encode(memberB, "/b/2.0"), MergedChapterPath.encode(memberA, "/a/1.0"))

                assertEquals(listOf(memberA), source.fetched)
                assertEquals(expected, refresh.chapters.map { chapter -> chapter.path })
                assertEquals(expected, refresh.result.added)
                assertEquals(listOf("Source 3", "Source 2"), refresh.chapters.map { chapter -> chapter.scanlator })
                assertEquals(listOf("/a/1.0"), fixture.chapterPaths(memberA))
                assertEquals(expected, fixture.chapterPaths(mergeKey))
                assertEquals(expected, merged.chapters(mergeKey).map { chapter -> chapter.path })
                assertEquals(listOf(memberA), source.fetched)
            }
        }

    @Test
    fun `a failing member keeps its stored chapters and a merge left with none fails`() =
        runTest {
            MergeFixture(StandardTestDispatcher(testScheduler)).use { fixture ->
                val source = FakeUpdateSource()
                val merged = MergedSource(fixture.database, source, StandardTestDispatcher(testScheduler))

                seed(fixture, isBUpdating = true)
                source.failing += memberA
                source.failing += memberB

                assertThrows<IOException> { merged.refresh(mergeKey, fetchedAt = 5L) }
                assertTrue(fixture.chapterPaths(mergeKey).isEmpty())

                fixture.store(memberA, 1.0)
                val refresh = checkNotNull(merged.refresh(mergeKey, fetchedAt = 6L))

                assertEquals(listOf(MergedChapterPath.encode(memberA, "/a/1.0")), refresh.chapters.map { it.path })
            }
        }

    @Test
    fun `chapters whose sources send no number are matched by the number in their names`() =
        runTest {
            MergeFixture(StandardTestDispatcher(testScheduler)).use { fixture ->
                val source = FakeUpdateSource()
                val merged = MergedSource(fixture.database, source, StandardTestDispatcher(testScheduler))

                seed(fixture, isBUpdating = true)
                // As an earlier version left it: both copies in the merge without a number, the second one read.
                val mergeId =
                    fixture.queries
                        .workByKey(source_id = MERGED_SOURCE_ID, path = "merged:1")
                        .executeAsOne()
                        .id
                val oldCopy = MergedChapterPath.encode(memberB, "/b/1")

                fixture.queries.insertChapter(
                    work_id = mergeId,
                    path = oldCopy,
                    title = "Vol.1 Ch.1 - Start",
                    source_order = 0L,
                    position = 0L,
                    read = true,
                    bookmarked = false,
                )
                source.chapterLists[memberA] =
                    listOf(
                        SourceChapter(path = "/a/2", title = "Chapter 2"),
                        SourceChapter(path = "/a/1", title = "Chapter 1"),
                    )
                source.chapterLists[memberB] =
                    listOf(
                        SourceChapter(path = "/b/3", title = "Vol.1 Ch.3"),
                        SourceChapter(path = "/b/1", title = "Vol.1 Ch.1 - Start"),
                    )

                val refresh = checkNotNull(merged.refresh(mergeKey, fetchedAt = 5L))
                val stored = fixture.queries.chapters(mergeId).executeAsList()

                assertEquals(listOf(3.0, 2.0, 1.0), refresh.chapters.map { chapter -> chapter.chapterNumber })
                assertEquals(listOf(3.0, 2.0, 1.0), stored.map { chapter -> chapter.chapter_number })
                assertEquals(listOf(false, false, true), stored.map { chapter -> chapter.read })
            }
        }

    @Test
    fun `the details come from the info member with its title`() =
        runTest {
            MergeFixture(StandardTestDispatcher(testScheduler)).use { fixture ->
                val merged = MergedSource(fixture.database, FakeUpdateSource(), StandardTestDispatcher(testScheduler))

                seed(fixture, isBUpdating = true)

                assertEquals("Details /a", merged.details(mergeKey).title)
            }
        }

    @Test
    fun `a merged work updates even when its info member is fetched only once`() =
        runTest {
            MergeFixture(StandardTestDispatcher(testScheduler)).use { fixture ->
                val sources = FakeUpdateSource().apply { updateStrategy = UpdateStrategy.ONLY_FETCH_ONCE }
                val merged = MergedSource(fixture.database, sources, StandardTestDispatcher(testScheduler))

                seed(fixture, isBUpdating = true)

                assertEquals(UpdateStrategy.ALWAYS_UPDATE, merged.details(mergeKey).updateStrategy)
            }
        }

    @Test
    fun `the library update refreshes a merged work through its members`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            MergeFixture(dispatcher).use { fixture ->
                val source = FakeUpdateSource()
                val merged = MergedSource(fixture.database, source, dispatcher)
                val updater =
                    LibraryUpdater(
                        source = MergedLibraryUpdateSource(sources = source, merged = merged, mergedName = "Merged"),
                        chapterSync = fixture.chapterSync,
                        candidateReader = LibraryUpdateCandidateReader(fixture.database),
                        tracking = FakeLibraryTrackSync(),
                        clock = { 7L },
                        ioDispatcher = dispatcher,
                    )

                seed(fixture, isBUpdating = true)
                source.chapterLists[memberA] = listOf(MergeFixture.chapter(memberA, 2.0))
                source.chapterLists[memberB] =
                    listOf(MergeFixture.chapter(memberB, 2.0), MergeFixture.chapter(memberB, 1.0))

                val report = updater.run(LibraryUpdateRequest(), LibraryUpdateSettings(isRefreshingCovers = false))
                val news = report.newChapters.single()

                // Members are out of the library, so only the merge is a candidate; it fetches both members.
                assertEquals(setOf(memberA, memberB), source.fetched.toSet())
                assertEquals(mergeKey, news.work.key)
                assertEquals(
                    listOf(MergedChapterPath.encode(memberA, "/a/2.0"), MergedChapterPath.encode(memberB, "/b/1.0")),
                    news.chapterPaths,
                )
                assertEquals(listOf("/b/2.0", "/b/1.0"), fixture.chapterPaths(memberB))
            }
        }

    private fun seed(
        fixture: MergeFixture,
        isBUpdating: Boolean,
    ) {
        val mergeId = fixture.work(mergeKey, isFavorite = true)
        val aId = fixture.work(memberA, isFavorite = false)
        val bId = fixture.work(memberB, isFavorite = false)

        fixture.member(mergeId = mergeId, memberId = aId, priority = 0, isInfo = true)
        fixture.member(mergeId = mergeId, memberId = bId, priority = 1, getChapterUpdates = isBUpdating)
    }
}
