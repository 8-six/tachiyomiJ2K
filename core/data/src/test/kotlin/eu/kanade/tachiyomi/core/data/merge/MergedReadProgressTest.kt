package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.core.data.MergeRepository
import eu.kanade.tachiyomi.core.data.update.FakeUpdateSource
import eu.kanade.tachiyomi.core.database.Chapter
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MergedReadProgressTest {
    private val base = WorkKey(sourceId = 1L, path = "/a")
    private val other = WorkKey(sourceId = 2L, path = "/b")

    @Test
    fun `merging carries read, last page and bookmarks from the members`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            MergeFixture(dispatcher).use { fixture ->
                val mergeKey = mergedWithProgress(fixture, dispatcher)
                val merged = chaptersByPath(fixture, mergeKey)

                val ownRead = checkNotNull(merged[MergedChapterPath.encode(base, "/a/1.0")])
                val sameNumber = checkNotNull(merged[MergedChapterPath.encode(base, "/a/2.0")])
                val bookmarked = checkNotNull(merged[MergedChapterPath.encode(other, "/b/3.0")])

                assertTrue(ownRead.read)
                assertEquals(7L, ownRead.position)
                // Read in the other member under the same number, so read here too.
                assertTrue(sameNumber.read)
                assertTrue(bookmarked.bookmarked)
                assertEquals(3L, bookmarked.bookmark_color)
                assertFalse(bookmarked.read)
            }
        }

    @Test
    fun `unmerging carries what was read in the merge back to the restored member`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            MergeFixture(dispatcher).use { fixture ->
                val mergeKey = mergedWithProgress(fixture, dispatcher)
                val mergeId =
                    fixture.queries
                        .workByKey(source_id = mergeKey.sourceId, path = mergeKey.path)
                        .executeAsOne()
                        .id

                fixture.queries.saveProgress(
                    position = 9L,
                    read = true,
                    work_id = mergeId,
                    path = MergedChapterPath.encode(other, "/b/3.0"),
                )
                fixture.store(base, 3.0, 2.0, 1.0)

                val restored = MergeRepository(fixture.database, dispatcher).unmerge(mergeKey)
                val chapters = chaptersByPath(fixture, base)

                assertEquals(base, restored)
                assertTrue(checkNotNull(chapters["/a/2.0"]).read)
                // Read in the merge from the other member: carried by its number.
                assertTrue(checkNotNull(chapters["/a/3.0"]).read)
            }
        }

    @Test
    fun `merging carries a read recognised from the member title when no number is stored`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            MergeFixture(dispatcher).use { fixture ->
                fixture.work(base, isFavorite = true)
                fixture.work(other, isFavorite = false)
                val baseId = workId(fixture, base)
                val otherId = workId(fixture, other)

                fixture.insertChapter(workId = baseId, path = "/a/2", title = "Chapter 2")
                fixture.insertChapter(workId = otherId, path = "/b/2", title = "Capítulo 2", read = true)

                val mergeKey =
                    checkNotNull(MergeRepository(fixture.database, dispatcher).merge(baseKey = base, otherKey = other))
                val source =
                    FakeUpdateSource().apply {
                        chapterLists[base] = emptyList()
                        chapterLists[other] = emptyList()
                    }

                MergedSource(fixture.database, source, dispatcher).refresh(mergeKey, fetchedAt = 2L)
                val chapter = checkNotNull(chaptersByPath(fixture, mergeKey)[MergedChapterPath.encode(base, "/a/2")])

                assertEquals(2.0, chapter.chapter_number)
                assertTrue(chapter.read)
            }
        }

    @Test
    fun `unmerging exports read numbers recognised from titles when members store no number`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            MergeFixture(dispatcher).use { fixture ->
                fixture.work(base, isFavorite = true)
                fixture.work(other, isFavorite = false)
                val baseId = workId(fixture, base)
                val otherId = workId(fixture, other)

                for (key in listOf(base, other)) {
                    val id = if (key == base) baseId else otherId
                    val prefix = key.path

                    fixture.insertChapter(
                        workId = id,
                        path = "$prefix/2",
                        title = "Chapter 2",
                        sourceOrder = 1L,
                    )
                    fixture.insertChapter(
                        workId = id,
                        path = "$prefix/3",
                        title = "Capítulo 3",
                        sourceOrder = 0L,
                    )
                }

                val repository = MergeRepository(fixture.database, dispatcher)
                val mergeKey = checkNotNull(repository.merge(baseKey = base, otherKey = other))
                val mergeId = workId(fixture, mergeKey)

                for ((path, title) in listOf("/b/2" to "Chapter 2", "/b/3" to "Capítulo 3")) {
                    fixture.queries.insertChapter(
                        work_id = mergeId,
                        path = MergedChapterPath.encode(other, path),
                        title = title,
                        source_order = 0L,
                        position = 0L,
                        read = true,
                        bookmarked = false,
                    )
                }

                assertEquals(base, repository.unmerge(mergeKey = mergeKey, isKeepingAll = true))
                val chapters = chaptersByPath(fixture, base)

                assertTrue(checkNotNull(chapters["/a/2"]).read)
                assertTrue(checkNotNull(chapters["/a/3"]).read)
            }
        }

    private suspend fun mergedWithProgress(
        fixture: MergeFixture,
        dispatcher: CoroutineDispatcher,
    ): WorkKey {
        fixture.work(base, isFavorite = true)
        fixture.work(other, isFavorite = false)
        fixture.store(base, 2.0, 1.0)
        fixture.store(other, 3.0, 2.0)

        val baseId = workId(fixture, base)
        val otherId = workId(fixture, other)

        fixture.queries.saveProgress(position = 7L, read = true, work_id = baseId, path = "/a/1.0")
        fixture.queries.saveProgress(position = 4L, read = true, work_id = otherId, path = "/b/2.0")
        fixture.queries.setChapterBookmark(bookmarked = true, bookmark_color = 3L, work_id = otherId, path = "/b/3.0")

        val mergeKey =
            checkNotNull(MergeRepository(fixture.database, dispatcher).merge(baseKey = base, otherKey = other))

        val source =
            FakeUpdateSource().apply {
                chapterLists[base] = emptyList()
                chapterLists[other] = emptyList()
            }

        MergedSource(fixture.database, source, dispatcher).refresh(mergeKey, fetchedAt = 2L)

        return mergeKey
    }

    private fun MergeFixture.insertChapter(
        workId: Long,
        path: String,
        title: String,
        read: Boolean = false,
        sourceOrder: Long = 0L,
    ) {
        queries.insertChapter(
            work_id = workId,
            path = path,
            title = title,
            source_order = sourceOrder,
            position = 0L,
            read = read,
            bookmarked = false,
        )
    }

    private fun workId(
        fixture: MergeFixture,
        key: WorkKey,
    ): Long =
        fixture.queries
            .workByKey(source_id = key.sourceId, path = key.path)
            .executeAsOne()
            .id

    private fun chaptersByPath(
        fixture: MergeFixture,
        key: WorkKey,
    ): Map<String, Chapter> =
        fixture.queries
            .chapters(workId(fixture, key))
            .executeAsList()
            .associateBy { chapter -> chapter.path }
}
