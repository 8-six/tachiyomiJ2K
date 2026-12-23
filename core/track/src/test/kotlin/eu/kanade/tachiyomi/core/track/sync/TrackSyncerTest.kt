package eu.kanade.tachiyomi.core.track.sync

import eu.kanade.tachiyomi.core.track.TrackerException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class TrackSyncerTest {
    @Test
    fun `a chapter read past a tracker's progress goes to every logged-in tracker of the work`() =
        runTest {
            withSyncFixture(this) {
                insertChapters(1.0, 2.0, 3.0)
                alpha.logIn()
                track(alpha, lastChapterRead = 2f)
                track(beta, lastChapterRead = 1f)

                syncer.chapterRead(key, "/c3")
                advanceUntilIdle()

                assertEquals(listOf(3f), alpha.updates.map { track -> track.lastChapterRead })
                assertEquals(3f, storedLastRead(alpha))
                // Beta isn't logged in: its track stays as it was and nothing waits for it.
                assertTrue(beta.updates.isEmpty())
                assertEquals(1f, storedLastRead(beta))
                assertTrue(backlog.stored.isEmpty())
            }
        }

    @Test
    fun `a chapter at or behind the tracker's progress sends nothing, nor does reading with the setting off`() =
        runTest {
            withSyncFixture(this) {
                insertChapters(1.0, 2.0, 3.0)
                alpha.logIn()
                track(alpha, lastChapterRead = 2f)

                syncer.chapterRead(key, "/c2")
                syncer.chapterRead(key, "/c1")
                conditions.isUpdatedAfterReading = false
                syncer.chapterRead(key, "/c3")
                advanceUntilIdle()

                assertTrue(alpha.updates.isEmpty())
                assertEquals(2f, storedLastRead(alpha))
            }
        }

    @Test
    fun `offline, the update waits in the backlog and a flush online sends it`() =
        runTest {
            withSyncFixture(this) {
                insertChapters(1.0, 2.0, 3.0)
                alpha.logIn()
                track(alpha, lastChapterRead = 1f)
                conditions.isOnline = false

                syncer.chapterRead(key, "/c2")
                syncer.chapterRead(key, "/c3")
                advanceUntilIdle()

                assertTrue(alpha.updates.isEmpty())
                // The furthest chapter is kept, one entry per track.
                assertEquals(setOf("1:3.0:1:/blue"), backlog.stored)
                assertEquals(2, backlog.scheduledFlushes)

                conditions.isOnline = true

                assertTrue(syncer.flushBacklog())
                assertEquals(listOf(3f), alpha.updates.map { track -> track.lastChapterRead })
                assertEquals(3f, storedLastRead(alpha))
                assertTrue(backlog.stored.isEmpty())
            }
        }

    @Test
    fun `a failure the network may fix waits for a retry, a refusal is dropped`() =
        runTest {
            withSyncFixture(this) {
                insertChapters(1.0, 2.0)
                alpha.logIn()
                beta.logIn()
                track(alpha, lastChapterRead = 1f)
                track(beta, lastChapterRead = 1f)
                alpha.failure = IOException("timeout")
                beta.failure = TrackerException.Unauthorized(beta.id)

                syncer.chapterRead(key, "/c2")
                advanceUntilIdle()

                assertEquals(setOf("1:2.0:1:/blue"), backlog.stored)
                assertEquals(1f, storedLastRead(alpha))

                alpha.failure = TrackerException.Http(syncId = alpha.id, code = SERVER_ERROR)

                assertFalse(syncer.flushBacklog())
                assertEquals(setOf("1:2.0:1:/blue"), backlog.stored)

                alpha.failure = null

                assertTrue(syncer.flushBacklog())
                assertEquals(2f, storedLastRead(alpha))
                assertTrue(beta.updates.isEmpty())
            }
        }

    @Test
    fun `a flush drops entries it can't read, for a lost track, or already behind the tracker`() =
        runTest {
            withSyncFixture(this) {
                alpha.logIn()
                beta.logIn()
                track(alpha, lastChapterRead = 5f)
                backlog.stored =
                    setOf(
                        // J2K's own format names a work by another database's id.
                        "12:1:4.0",
                        "1:3.0:1:/blue",
                        "2:3.0:1:/blue",
                        "1:3.0:1:/gone",
                    )

                assertTrue(syncer.flushBacklog())
                assertTrue(alpha.updates.isEmpty())
                assertTrue(beta.updates.isEmpty())
                assertTrue(backlog.stored.isEmpty())
            }
        }

    @Test
    fun `marking chapters read waits a moment and sends only the furthest mark`() =
        runTest {
            withSyncFixture(this) {
                insertChapters(1.0, 2.0, 3.0, 4.0)
                alpha.logIn()
                track(alpha, lastChapterRead = 0f)

                syncer.chaptersMarkedRead(key, listOf("/c1", "/c2"))
                advanceTimeBy(DELAY_MILLIS / 2)
                syncer.chaptersMarkedRead(key, listOf("/c4"))
                advanceTimeBy(DELAY_MILLIS / 2)
                // A lower mark doesn't replace a waiting higher one.
                syncer.chaptersMarkedRead(key, listOf("/c3"))
                advanceTimeBy(DELAY_MILLIS / 2)

                assertTrue(alpha.updates.isEmpty())

                advanceUntilIdle()

                assertEquals(listOf(4f), alpha.updates.map { track -> track.lastChapterRead })
            }
        }

    @Test
    fun `marking chapters read sends nothing with the setting off`() =
        runTest {
            withSyncFixture(this) {
                insertChapters(1.0, 2.0)
                alpha.logIn()
                track(alpha, lastChapterRead = 0f)
                conditions.isUpdatedWhenMarkedRead = false

                syncer.chaptersMarkedRead(key, listOf("/c2"))
                advanceUntilIdle()

                assertTrue(alpha.updates.isEmpty())
            }
        }

    @Test
    fun `a refresh stores each tracker's progress but syncs chapters only for an enhanced tracker`() =
        runTest {
            withSyncFixture(this) {
                insertChapters(1.0, 2.0, 3.0, 4.0)
                alpha.logIn()
                server.loginNoop()
                track(alpha, lastChapterRead = 0f)
                track(server, lastChapterRead = 0f)
                alpha.remoteLastRead = 4f
                server.remoteLastRead = 2f

                syncer.refresh(key)

                assertEquals(4f, storedLastRead(alpha))
                assertEquals(2f, storedLastRead(server))
                assertEquals(listOf("/c1", "/c2"), readPaths())
                assertTrue(alpha.updates.isEmpty())
            }
        }

    @Test
    fun `two-way sync marks the unbroken run read and catches a tracker behind up`() =
        runTest {
            withSyncFixture(this) {
                // A second volume restarting at 1 must not follow the tracker's chapter 3.
                insertChapters(1.0, 2.0, 3.0, 4.0, 1.0, readCount = 1)
                alpha.logIn()
                beta.logIn()
                track(alpha, lastChapterRead = 0f)
                track(beta, lastChapterRead = 0f)
                conditions.isProgressSyncedFromTrackers = true
                alpha.remoteLastRead = 3f
                beta.remoteLastRead = 0f

                syncer.refresh(key)

                assertEquals(listOf("/c1", "/c2", "/c3"), readPaths())
                assertTrue(alpha.updates.isEmpty())
                // The second volume's unread chapter 1 ends the library's read run, so beta catches up to 1 only.
                assertEquals(listOf(1f), beta.updates.map { track -> track.lastChapterRead })
                assertEquals(1f, storedLastRead(beta))
            }
        }

    @Test
    fun `a progress sync skips plain trackers unless their progress syncs to the library`() =
        runTest {
            withSyncFixture(this) {
                insertChapters(1.0, 2.0)
                alpha.logIn()
                server.loginNoop()
                track(alpha, lastChapterRead = 0f)
                track(server, lastChapterRead = 0f)
                alpha.remoteLastRead = 2f
                server.remoteLastRead = 1f

                syncer.syncProgress(key)

                assertTrue(alpha.refreshes.isEmpty())
                assertEquals(listOf("/c1"), readPaths())

                conditions.isProgressSyncedFromTrackers = true
                syncer.syncProgress(key)

                assertEquals(listOf("/c1", "/c2"), readPaths())
            }
        }

    @Test
    fun `one tracker's failure doesn't stop the others`() =
        runTest {
            withSyncFixture(this) {
                alpha.logIn()
                beta.logIn()
                track(alpha, lastChapterRead = 0f)
                track(beta, lastChapterRead = 0f)
                alpha.failure = IllegalStateException("unexpected reply")
                beta.remoteLastRead = 2f

                syncer.refresh(key)

                assertEquals(0f, storedLastRead(alpha))
                assertEquals(2f, storedLastRead(beta))
            }
        }

    @Test
    fun `refreshing one tracker leaves the others alone and reports its failure`() =
        runTest {
            withSyncFixture(this) {
                insertChapters(1.0, 2.0)
                alpha.logIn()
                beta.logIn()
                track(alpha, lastChapterRead = 0f)
                track(beta, lastChapterRead = 0f)
                conditions.isProgressSyncedFromTrackers = true
                alpha.remoteLastRead = 2f
                beta.remoteLastRead = 1f

                syncer.refresh(key, alpha.id)

                assertEquals(2f, storedLastRead(alpha))
                assertEquals(0f, storedLastRead(beta))
                assertEquals(listOf("/c1", "/c2"), readPaths())

                alpha.failure = IllegalStateException("unexpected reply")
                val error =
                    try {
                        syncer.refresh(key, alpha.id)
                        null
                    } catch (e: IOException) {
                        e
                    }

                // The callers handle IOException only.
                assertTrue(error is TrackerException.InvalidResponse)
            }
        }

    @Test
    fun `incognito keeps no progress, except for a work with trackers`() =
        runTest {
            withSyncFixture(this) {
                assertTrue(syncer.isProgressKept(key))

                conditions.incognitoSources += key.sourceId

                assertFalse(syncer.isProgressKept(key))

                track(alpha, lastChapterRead = 0f)

                assertTrue(syncer.isProgressKept(key))
            }
        }

    private companion object {
        const val DELAY_MILLIS = TrackSyncer.MARKED_READ_DELAY_MILLIS
        const val SERVER_ERROR = 503
    }
}
