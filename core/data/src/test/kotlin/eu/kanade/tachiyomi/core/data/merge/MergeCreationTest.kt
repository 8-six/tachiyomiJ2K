package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.core.data.MergeRepository
import eu.kanade.tachiyomi.core.data.MergedChapterCount
import eu.kanade.tachiyomi.core.data.WorkSeed
import eu.kanade.tachiyomi.core.data.attachCategory
import eu.kanade.tachiyomi.core.data.insertCategoryRow
import eu.kanade.tachiyomi.core.data.insertWorkRow
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MergeCreationTest {
    private val base = WorkKey(sourceId = 1L, path = "/base")
    private val other = WorkKey(sourceId = 2L, path = "/other")
    private val third = WorkKey(sourceId = 3L, path = "/third")

    @Test
    fun `the merged work keeps the title and details the user edited on the base`() =
        runTest {
            MergeFixture(StandardTestDispatcher(testScheduler)).use { fixture ->
                val queries = fixture.queries
                val baseId = fixture.work(base, isFavorite = true)

                fixture.work(other, isFavorite = false)
                queries.insertWorkCustomInfo(
                    work_id = baseId,
                    title = "My title",
                    artist = null,
                    author = "Me",
                    description = null,
                    status = null,
                    genres_overridden = 1L,
                    cover = null,
                )
                queries.insertWorkCustomGenre(work_id = baseId, position = 0L, name = "Mine")

                val repository = MergeRepository(fixture.database, StandardTestDispatcher(testScheduler))
                val mergedKey = checkNotNull(repository.merge(baseKey = base, otherKey = other))
                val mergedId =
                    queries.workByKey(source_id = mergedKey.sourceId, path = mergedKey.path).executeAsOne().id
                val info = queries.customInfoByWork(mergedId).executeAsOne()

                assertEquals("My title", info.title)
                assertEquals("Me", info.author)
                assertEquals(listOf("Mine"), queries.customGenresByWork(mergedId).executeAsList())
            }
        }

    @Test
    fun `merging two works makes a merged work in the base's place`() =
        runTest {
            MergeFixture(StandardTestDispatcher(testScheduler)).use { fixture ->
                val queries = fixture.queries
                val baseId =
                    queries.insertWorkRow(
                        WorkSeed(
                            sourceId = base.sourceId,
                            path = base.path,
                            title = "Base",
                            author = "A",
                            dateAdded = 5L,
                        ),
                    )
                val category = queries.insertCategoryRow(name = "Reading", kind = MediaKind.MANGA)

                fixture.work(other, isFavorite = true)
                queries.attachCategory(workId = baseId, categoryId = category)
                queries.insertWorkGenre(work_id = baseId, position = 0L, name = "Action")

                val repository = MergeRepository(fixture.database, StandardTestDispatcher(testScheduler))
                val mergedKey = checkNotNull(repository.merge(baseKey = base, otherKey = other))
                val merged = queries.workByKey(source_id = mergedKey.sourceId, path = mergedKey.path).executeAsOne()
                val members = repository.getMembers(mergedKey)

                assertEquals(MERGED_SOURCE_ID, mergedKey.sourceId)
                assertEquals("Base", merged.title)
                assertEquals("A", merged.author)
                assertEquals(5L, merged.date_added)
                assertTrue(merged.favorite)
                assertEquals(listOf("Reading"), queries.categoriesByWork(merged.id).executeAsList().map { it.name })
                assertEquals(listOf("Action"), queries.genresByWork(merged.id).executeAsList())
                assertEquals(listOf(base, other), members.map { member -> member.memberKey })
                assertEquals(listOf(0, 1), members.map { member -> member.priority })
                assertEquals(listOf(true, false), members.map { member -> member.isInfo })
                assertFalse(isFavorite(fixture, base))
                assertFalse(isFavorite(fixture, other))
            }
        }

    @Test
    fun `merging into a merged work adds the other last`() =
        runTest {
            MergeFixture(StandardTestDispatcher(testScheduler)).use { fixture ->
                fixture.work(base, isFavorite = true)
                fixture.work(other, isFavorite = false)
                fixture.work(third, isFavorite = true)

                val repository = MergeRepository(fixture.database, StandardTestDispatcher(testScheduler))
                val mergedKey = checkNotNull(repository.merge(baseKey = base, otherKey = other))
                val again = repository.merge(baseKey = mergedKey, otherKey = third)
                val twice = repository.merge(baseKey = mergedKey, otherKey = third)

                assertEquals(mergedKey, again)
                assertEquals(mergedKey, twice)
                assertEquals(listOf(base, other, third), repository.getMembers(mergedKey).map { it.memberKey })
                assertEquals(listOf(0, 1, 2), repository.getMembers(mergedKey).map { it.priority })
                assertFalse(isFavorite(fixture, third))
            }
        }

    @Test
    fun `pairs that can't be merged change nothing`() =
        runTest {
            MergeFixture(StandardTestDispatcher(testScheduler)).use { fixture ->
                val local = WorkKey(sourceId = 0L, path = "/local")
                val novel = WorkKey(sourceId = 4L, path = "/novel")

                fixture.work(base, isFavorite = true)
                fixture.work(other, isFavorite = true)
                fixture.work(local, isFavorite = true)
                fixture.queries.insertWorkRow(
                    WorkSeed(sourceId = novel.sourceId, path = novel.path, kind = MediaKind.NOVEL),
                )

                val repository = MergeRepository(fixture.database, StandardTestDispatcher(testScheduler))
                val mergedKey = checkNotNull(repository.merge(baseKey = base, otherKey = other))

                assertNull(repository.merge(baseKey = base, otherKey = base))
                assertNull(repository.merge(baseKey = local, otherKey = other))
                assertNull(repository.merge(baseKey = other, otherKey = local))
                assertNull(repository.merge(baseKey = base, otherKey = novel))
                assertNull(repository.merge(baseKey = base, otherKey = mergedKey))
                assertNull(repository.merge(baseKey = base, otherKey = WorkKey(sourceId = 9L, path = "/missing")))
                assertTrue(isFavorite(fixture, local))
                assertEquals(1L, fixture.queries.mergeCountOfMember(workId(fixture, base)).executeAsOne())
            }
        }

    @Test
    fun `unmerging puts the info member back in the library`() =
        runTest {
            MergeFixture(StandardTestDispatcher(testScheduler)).use { fixture ->
                val queries = fixture.queries
                val category = queries.insertCategoryRow(name = "Reading", kind = MediaKind.MANGA)

                fixture.work(base, isFavorite = true)
                fixture.work(other, isFavorite = true)

                val repository = MergeRepository(fixture.database, StandardTestDispatcher(testScheduler))
                val mergedKey = checkNotNull(repository.merge(baseKey = base, otherKey = other))

                queries.attachCategory(workId = workId(fixture, mergedKey), categoryId = category)
                repository.saveMember(
                    mergeKey = mergedKey,
                    member = repository.getMembers(mergedKey)[0].copy(isInfo = false),
                )
                repository.saveMember(
                    mergeKey = mergedKey,
                    member = repository.getMembers(mergedKey)[1].copy(isInfo = true),
                )

                assertEquals(other, repository.unmerge(mergedKey))
                assertFalse(fixture.exists(mergedKey))
                assertTrue(isFavorite(fixture, other))
                assertEquals(
                    listOf("Reading"),
                    queries.categoriesByWork(workId(fixture, other)).executeAsList().map { it.name },
                )
                assertNull(repository.unmerge(mergedKey))
            }
        }

    @Test
    fun `unmerging can put every member back in the library, with its category and what was read`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            MergeFixture(dispatcher).use { fixture ->
                val queries = fixture.queries
                val category = queries.insertCategoryRow(name = "Reading", kind = MediaKind.MANGA)

                fixture.work(base, isFavorite = true)
                fixture.work(other, isFavorite = false)
                fixture.store(other, 1.0)

                val repository = MergeRepository(fixture.database, dispatcher)
                val mergedKey = checkNotNull(repository.merge(baseKey = base, otherKey = other))
                val mergeId = workId(fixture, mergedKey)

                queries.attachCategory(workId = mergeId, categoryId = category)
                queries.insertChapter(
                    work_id = mergeId,
                    path = MergedChapterPath.encode(other, fixture.chapterPaths(other).single()),
                    title = "Chapter 1",
                    source_order = 0L,
                    position = 0L,
                    read = true,
                    bookmarked = false,
                )

                assertEquals(
                    mapOf(base to MergedChapterCount(), other to MergedChapterCount(stored = 1, used = 1)),
                    repository.chapterCounts(mergedKey),
                )
                assertEquals(base, repository.unmerge(mergeKey = mergedKey, isKeepingAll = true))

                for (key in listOf(base, other)) {
                    assertTrue(isFavorite(fixture, key))
                    assertEquals(
                        listOf("Reading"),
                        queries.categoriesByWork(workId(fixture, key)).executeAsList().map { it.name },
                    )
                }

                assertTrue(
                    queries
                        .chapters(workId(fixture, other))
                        .executeAsList()
                        .single()
                        .read,
                )
            }
        }

    @Test
    fun `a merge out of the library leaves the work it gives back`() =
        runTest {
            MergeFixture(StandardTestDispatcher(testScheduler)).use { fixture ->
                fixture.work(base, isFavorite = false)
                fixture.work(other, isFavorite = false)

                val repository = MergeRepository(fixture.database, StandardTestDispatcher(testScheduler))
                val mergedKey = checkNotNull(repository.merge(baseKey = base, otherKey = other))

                assertEquals(base, repository.unmerge(mergedKey))
                // It is opened in the merge's place, so it has to be there.
                assertTrue(fixture.exists(base))
                assertFalse(fixture.exists(other))
            }
        }

    private fun isFavorite(
        fixture: MergeFixture,
        key: WorkKey,
    ): Boolean =
        fixture.queries
            .workByKey(source_id = key.sourceId, path = key.path)
            .executeAsOne()
            .favorite

    private fun workId(
        fixture: MergeFixture,
        key: WorkKey,
    ): Long =
        fixture.queries
            .workByKey(source_id = key.sourceId, path = key.path)
            .executeAsOne()
            .id
}
