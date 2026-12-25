package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.merge.MergedCovers
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MergeRepositoryTest {
    private val mergeKey = WorkKey(sourceId = 1L, path = "/merge")
    private val memberA = WorkKey(sourceId = 2L, path = "/a")
    private val memberB = WorkKey(sourceId = 3L, path = "/b")

    @Test
    fun `members are ordered by priority and updated in place`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                seedWorks(database)
                val repository = MergeRepository(database, dispatcher)
                val isASaved =
                    repository.saveMember(
                        mergeKey = mergeKey,
                        member = member(memberKey = memberA, priority = 2),
                    )
                val isBSaved =
                    repository.saveMember(
                        mergeKey = mergeKey,
                        member =
                            member(
                                memberKey = memberB,
                                priority = 1,
                                isInfo = true,
                                getChapterUpdates = false,
                            ),
                    )
                val savedMembers = repository.getMembers(mergeKey)
                val isAUpdated =
                    repository.saveMember(
                        mergeKey = mergeKey,
                        member = member(memberKey = memberA, priority = 0, isInfo = true),
                    )
                val updatedMembers = repository.getMembers(mergeKey)
                val isDeleted = repository.deleteMember(mergeKey, memberB)
                val isDeletedAgain = repository.deleteMember(mergeKey, memberB)

                assertTrue(isASaved)
                assertTrue(isBSaved)
                assertEquals(listOf(memberB, memberA), savedMembers.map { it.memberKey })
                assertEquals(true, savedMembers.first().isInfo)
                assertEquals(false, savedMembers.first().getChapterUpdates)
                assertTrue(isAUpdated)
                assertEquals(listOf(memberA, memberB), updatedMembers.map { it.memberKey })
                assertEquals(0, updatedMembers.first().priority)
                assertTrue(isDeleted)
                assertFalse(isDeletedAgain)
                assertEquals(listOf(memberA), repository.getMembers(mergeKey).map { it.memberKey })
            }
        }

    @Test
    fun `a merged cover is traced to the member that serves it`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                seedWorks(database)
                database.libraryQueries.insertWork(
                    source_id = 7L,
                    path = "/covered",
                    title = "Covered",
                    kind = "MANGA",
                    favorite = true,
                    artist = null,
                    author = null,
                    description = null,
                    status = 0L,
                    thumbnail_url = "https://x.org/c.jpg",
                    date_added = 0L,
                    chapter_flags = 0L,
                    viewer_flags = 0L,
                )
                val covers = MergedCovers(database, dispatcher)

                assertEquals(null, covers.sourceOf("https://x.org/c.jpg"))

                MergeRepository(database, dispatcher)
                    .saveMember(
                        mergeKey = mergeKey,
                        member = member(memberKey = WorkKey(sourceId = 7L, path = "/covered"), priority = 0),
                    )

                assertEquals(7L, covers.sourceOf("https://x.org/c.jpg"))
            }
        }

    @Test
    fun `replacing members validates the batch and keeps previous members on failure`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                seedWorks(database)
                val repository = MergeRepository(database, dispatcher)

                repository.saveMember(
                    mergeKey = mergeKey,
                    member = member(memberKey = memberA, priority = 5),
                )
                val isReplaced =
                    repository.replaceMembers(
                        mergeKey = mergeKey,
                        members =
                            listOf(
                                member(memberKey = memberB, priority = 1),
                                member(memberKey = memberA, priority = 3, getChapterUpdates = false),
                            ),
                    )
                val replacedMembers = repository.getMembers(mergeKey)
                val isInvalidDuplicate =
                    repository.replaceMembers(
                        mergeKey = mergeKey,
                        members = listOf(member(memberKey = memberA), member(memberKey = memberA)),
                    )
                val isInvalidSelf =
                    repository.replaceMembers(
                        mergeKey = mergeKey,
                        members = listOf(member(memberKey = mergeKey)),
                    )
                val isInvalidMissing =
                    repository.saveMember(
                        mergeKey = mergeKey,
                        member = member(memberKey = WorkKey(sourceId = 9L, path = "/missing")),
                    )
                val afterInvalid = repository.getMembers(mergeKey)

                assertTrue(isReplaced)
                assertEquals(listOf(memberB, memberA), replacedMembers.map { it.memberKey })
                assertEquals(3, replacedMembers.last().priority)
                assertFalse(replacedMembers.last().getChapterUpdates)
                assertFalse(isInvalidDuplicate)
                assertFalse(isInvalidSelf)
                assertFalse(isInvalidMissing)
                assertEquals(replacedMembers, afterInvalid)
            }
        }

    @Test
    fun `missing merge and self member are rejected without writing`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                seedWorks(database)
                val repository = MergeRepository(database, dispatcher)

                val isSelfSaved =
                    repository.saveMember(
                        mergeKey = mergeKey,
                        member = member(memberKey = mergeKey),
                    )
                val isMissingMergeSaved =
                    repository.saveMember(
                        mergeKey = WorkKey(sourceId = 9L, path = "/missing"),
                        member = member(memberKey = memberA),
                    )

                assertFalse(isSelfSaved)
                assertFalse(isMissingMergeSaved)
                assertTrue(repository.getMembers(mergeKey).isEmpty())
            }
        }

    private fun seedWorks(database: TachiDatabase) {
        val queries = database.libraryQueries

        queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/merge"))
        queries.insertWorkRow(WorkSeed(sourceId = 2L, path = "/a"))
        queries.insertWorkRow(WorkSeed(sourceId = 3L, path = "/b"))
    }

    private fun member(
        memberKey: WorkKey,
        priority: Int = 0,
        isInfo: Boolean = false,
        getChapterUpdates: Boolean = true,
    ): MergedMemberRecord =
        MergedMemberRecord(
            memberKey = memberKey,
            priority = priority,
            isInfo = isInfo,
            getChapterUpdates = getChapterUpdates,
        )
}
