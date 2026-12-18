package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.core.data.MergeRepository
import eu.kanade.tachiyomi.core.data.insertHistoryRow
import eu.kanade.tachiyomi.core.data.update.FakeUpdateSource
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MergeCleanupTest {
    private val mergeKey = WorkKey(sourceId = MERGED_SOURCE_ID, path = "merged:1")
    private val otherMergeKey = WorkKey(sourceId = MERGED_SOURCE_ID, path = "merged:2")
    private val hidden = WorkKey(sourceId = 2L, path = "/hidden")
    private val favorite = WorkKey(sourceId = 3L, path = "/favorite")
    private val shared = WorkKey(sourceId = 4L, path = "/shared")

    @Test
    fun `removing a member drops its merged chapters and history and the member if nothing else holds it`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            MergeFixture(dispatcher).use { fixture ->
                val mergeId = seed(fixture)
                val merged = MergedSource(fixture.database, FakeUpdateSource(), dispatcher)
                val repository = MergeRepository(fixture.database, dispatcher)
                val hiddenChapter = MergedChapterPath.encode(hidden, "/hidden/3.0")

                checkNotNull(merged.refresh(mergeKey, fetchedAt = 1L))
                fixture.queries.insertHistoryRow(workId = mergeId, chapterPath = hiddenChapter, lastRead = 9L)

                val isRemoved = repository.deleteMember(mergeKey, hidden)
                val members = repository.getMembers(mergeKey)

                assertTrue(isRemoved)
                assertFalse(fixture.exists(hidden))
                assertFalse(hiddenChapter in fixture.chapterPaths(mergeKey))
                assertTrue(
                    fixture.queries
                        .historyByWork(mergeId)
                        .executeAsList()
                        .isEmpty(),
                )
                assertEquals(listOf(favorite, shared), members.map { member -> member.memberKey })
                assertTrue(members.first().isInfo)
            }
        }

    @Test
    fun `deleting a merge keeps only members still in the library or in another merge`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            MergeFixture(dispatcher).use { fixture ->
                val mergeId = seed(fixture)
                val merged = MergedSource(fixture.database, FakeUpdateSource(), dispatcher)
                val repository = MergeRepository(fixture.database, dispatcher)

                checkNotNull(merged.refresh(mergeKey, fetchedAt = 1L))

                assertTrue(repository.deleteMerge(mergeKey))
                assertFalse(repository.deleteMerge(mergeKey))
                assertFalse(fixture.exists(mergeKey))
                assertFalse(fixture.exists(hidden))
                assertTrue(fixture.exists(favorite))
                assertTrue(fixture.exists(shared))
                assertEquals(0L, fixture.queries.mergeCountOfMember(mergeId).executeAsOne())
                assertTrue(
                    fixture.queries
                        .chapters(mergeId)
                        .executeAsList()
                        .isEmpty(),
                )
                assertEquals(listOf(shared), repository.getMembers(otherMergeKey).map { member -> member.memberKey })
            }
        }

    private suspend fun seed(fixture: MergeFixture): Long {
        val mergeId = fixture.work(mergeKey, isFavorite = true)
        val otherMergeId = fixture.work(otherMergeKey, isFavorite = true)
        val hiddenId = fixture.work(hidden, isFavorite = false)
        val favoriteId = fixture.work(favorite, isFavorite = true)
        val sharedId = fixture.work(shared, isFavorite = false)

        fixture.member(mergeId = mergeId, memberId = hiddenId, priority = 0, isInfo = true, getChapterUpdates = false)
        fixture.member(mergeId = mergeId, memberId = favoriteId, priority = 1, getChapterUpdates = false)
        fixture.member(mergeId = mergeId, memberId = sharedId, priority = 2, getChapterUpdates = false)
        fixture.member(mergeId = otherMergeId, memberId = sharedId, priority = 0)
        fixture.store(hidden, 3.0)
        fixture.store(favorite, 2.0)
        fixture.store(shared, 1.0)

        return mergeId
    }
}
