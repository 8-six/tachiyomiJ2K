package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class TrackingSheetViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `lists the signed in trackers and hides enhanced trackers of other sources`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                browser.logIn()
                server.logIn()
                val viewModel = viewModel()

                advanceUntilIdle()

                val items =
                    viewModel.state.value.items
                        .filter { it.isLogged }

                assertEquals(listOf(2), items.map { it.syncId })
                assertTrue(items[0].isLogged)
                assertFalse(viewModel.state.value.isLoading)

                sources.classNames = mapOf(key.sourceId to FakeEnhancedTracker.SOURCE_CLASS)
                viewModel.onEvent(TrackingSheetEvent.Opened)
                advanceUntilIdle()

                assertEquals(
                    listOf(2, 6),
                    viewModel.state.value.items
                        .filter { it.isLogged }
                        .map { it.syncId },
                )
            }
        }

    @Test
    fun `follows the user's tracker order within logged in and logged out trackers`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                browser.logIn()
                order = listOf(2, 1)
                val viewModel = viewModel()

                advanceUntilIdle()

                assertEquals(
                    listOf(2, 1),
                    viewModel.state.value.items
                        .filter { it.isLogged }
                        .map { it.syncId },
                )

                order = listOf(1)
                viewModel.onEvent(TrackingSheetEvent.Opened)
                advanceUntilIdle()

                // A tracker the order doesn't name keeps its place after the named ones.
                assertEquals(
                    listOf(1, 2),
                    viewModel.state.value.items
                        .filter { it.isLogged }
                        .map { it.syncId },
                )
            }
        }

    @Test
    fun `log in opens the tracker's browser page and the sheet takes the redirect`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                val viewModel = viewModel()

                advanceUntilIdle()

                viewModel.onEvent(TrackingSheetEvent.LoginClicked(2))
                val url = checkNotNull(viewModel.state.value.authUrl)

                viewModel.onEvent(TrackingSheetEvent.AuthUrlOpened)
                sessions.complete("tachiyomij2k://fake-auth?code=1&state=${url.substringAfter("state=")}")
                // The exchange runs in the background scope, which only an explicit run drives.
                runCurrent()
                advanceUntilIdle()

                assertNull(viewModel.state.value.authUrl)
                assertEquals(
                    listOf(2 to true),
                    viewModel.state.value.items
                        .filter { it.isLogged }
                        .map { it.syncId to it.isLogged },
                )
                assertTrue(sessions.statuses.value.isEmpty())
            }
        }

    @Test
    fun `log in asks for the password in the sheet and keeps asking after a wrong one`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                val viewModel = viewModel()

                advanceUntilIdle()

                viewModel.onEvent(TrackingSheetEvent.LoginClicked(1))
                viewModel.onEvent(TrackingSheetEvent.CredentialsSubmitted(username = "reader", password = "wrong"))
                advanceUntilIdle()

                assertEquals(TrackingDialog.Login(1), viewModel.state.value.dialog)
                assertTrue(viewModel.state.value.message is TrackingMessage.Failed)

                viewModel
                    .onEvent(
                        TrackingSheetEvent.CredentialsSubmitted(username = "reader", password = FakeTracker.PASSWORD),
                    )
                advanceUntilIdle()

                assertNull(viewModel.state.value.dialog)
                assertTrue(tracker.isLogged)
            }
        }

    @Test
    fun `search then pick links the entry with the library's progress and dates`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                tracker.searchResults = listOf(FakeTracker.result(1, "Blue Period"), FakeTracker.result(1, "Blue Lock"))
                insertChapter(path = "/1", sourceOrder = 1L, number = 1.0, isRead = true)
                insertChapter(path = "/2", sourceOrder = 0L, number = 2.0, isRead = false)
                insertHistory(path = "/1", lastRead = DAY * 3)
                val viewModel = viewModel()

                advanceUntilIdle()

                viewModel.onEvent(TrackingSheetEvent.AddClicked(1))
                advanceUntilIdle()

                val search = checkNotNull(viewModel.state.value.search)

                assertEquals("Blue Period", search.query)
                assertEquals(listOf("Blue Period"), tracker.searches)
                assertEquals(listOf("Blue Period", "Blue Lock"), search.results.map { it.title })

                viewModel.onEvent(TrackingSheetEvent.ResultPicked(index = 0, isPrivate = false))
                advanceUntilIdle()

                val bound = tracker.bound.single()

                assertEquals(listOf(1), linked)

                assertEquals(1f, bound.lastChapterRead)
                assertEquals(DAY * 3, bound.startedReadingDate)
                assertNull(viewModel.state.value.search)
                assertEquals(1, viewModel.state.value.linkedCount)
                val stored = repository.getTracking(key).single()

                assertEquals(FakeTracker.LIBRARY_ID, stored.libraryId)
                assertEquals("Blue Period", stored.title)
                assertEquals(
                    "Blue Period",
                    viewModel.state.value
                        .item(1)
                        ?.entry
                        ?.title,
                )
            }
        }

    @Test
    fun `a lone result is picked, and links in private when asked`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                tracker.searchResults = listOf(FakeTracker.result(1, "Blue Period"))
                val viewModel = viewModel()

                advanceUntilIdle()

                viewModel.onEvent(TrackingSheetEvent.AddClicked(1))
                advanceUntilIdle()

                assertEquals(
                    0,
                    viewModel.state.value.search
                        ?.pickedIndex,
                )
                assertTrue(tracker.bound.isEmpty())

                viewModel.onEvent(TrackingSheetEvent.ResultPicked(index = 0, isPrivate = true))
                advanceUntilIdle()

                assertTrue(tracker.bound.single().isPrivate)
                assertNull(viewModel.state.value.search)
                assertEquals(
                    true,
                    viewModel.state.value
                        .item(1)
                        ?.entry
                        ?.isPrivate,
                )
            }
        }

    @Test
    fun `a lone result links right away on a tracker without private entries`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                tracker.supportsPrivateTracking = false
                tracker.searchResults = listOf(FakeTracker.result(1, "Blue Period"))
                val viewModel = viewModel()

                advanceUntilIdle()

                viewModel.onEvent(TrackingSheetEvent.AddClicked(1))
                advanceUntilIdle()

                assertFalse(tracker.bound.single().isPrivate)
                assertNull(viewModel.state.value.search)
            }
        }

    @Test
    fun `a failed search shows the error in the search`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                tracker.failure = IOException("offline")
                val viewModel = viewModel()

                advanceUntilIdle()

                viewModel.onEvent(TrackingSheetEvent.AddClicked(1))
                advanceUntilIdle()

                val search = checkNotNull(viewModel.state.value.search)

                assertEquals(TrackingError.NETWORK, search.error)
                assertFalse(search.isLoading)
            }
        }

    @Test
    fun `picking another entry asks to replace and can remove the old one from the tracker`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                val old = linked(this)

                tracker.searchResults = listOf(FakeTracker.result(1, "Blue Lock"), FakeTracker.result(1, "Blue Giant"))
                val viewModel = viewModel()

                advanceUntilIdle()

                viewModel.onEvent(TrackingSheetEvent.TitleClicked(1))
                advanceUntilIdle()
                viewModel.onEvent(TrackingSheetEvent.ResultPicked(index = 1, isPrivate = false))
                advanceUntilIdle()

                assertEquals(
                    TrackingDialog.Replace(syncId = 1, resultIndex = 1, isPrivate = false),
                    viewModel.state.value.dialog,
                )

                viewModel.onEvent(TrackingSheetEvent.ReplaceChosen(isRemovingOld = true))
                advanceUntilIdle()

                assertEquals(old.trackingUrl, tracker.removed.single().trackingUrl)
                assertEquals("Blue Giant", repository.getTracking(key).single().title)
                assertNull(viewModel.state.value.dialog)
                assertNull(viewModel.state.value.search)
            }
        }

    @Test
    fun `status completed fills the progress in and edits reach the tracker and the database`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                linked(this)
                val viewModel = viewModel()

                advanceUntilIdle()

                viewModel.onEvent(TrackingSheetEvent.StatusClicked(1))
                assertEquals(TrackingDialog.Status(1), viewModel.state.value.dialog)
                viewModel.onEvent(TrackingSheetEvent.StatusPicked(FakeTracker.COMPLETED))
                advanceUntilIdle()

                assertEquals(10f, tracker.updates.last().lastChapterRead)
                assertEquals(
                    TrackStatusLabel.COMPLETED,
                    viewModel.state.value
                        .item(1)
                        ?.entry
                        ?.status,
                )

                viewModel.onEvent(TrackingSheetEvent.ScoreClicked(1))
                viewModel.onEvent(TrackingSheetEvent.ScorePicked(7))
                advanceUntilIdle()
                viewModel.onEvent(TrackingSheetEvent.ChaptersClicked(1))
                viewModel.onEvent(TrackingSheetEvent.ChaptersPicked(4))
                advanceUntilIdle()
                viewModel.onEvent(TrackingSheetEvent.PrivateToggled(1))
                advanceUntilIdle()

                val stored = repository.getTracking(key).single()

                assertEquals(7f, stored.score)
                assertEquals(4f, stored.lastChapterRead)
                assertTrue(stored.isPrivate)
                val entry = checkNotNull(checkNotNull(viewModel.state.value.item(1)).entry)

                assertEquals("7", entry.score)
                assertEquals(7, entry.scoreIndex)
                assertEquals(4, entry.lastChapterRead)
            }
        }

    @Test
    fun `reading dates take the picked day, the suggestion or nothing`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                linked(this)
                insertChapter(path = "/1", sourceOrder = 0L, number = 1.0, isRead = true)
                insertHistory(path = "/1", lastRead = DAY * 2 + HOUR)
                val viewModel = viewModel()

                advanceUntilIdle()

                assertEquals(
                    DAY * 2 + HOUR,
                    viewModel.state.value
                        .item(1)
                        ?.entry
                        ?.startSuggestion,
                )

                viewModel.onEvent(TrackingSheetEvent.DateEditClicked(syncId = 1, date = TrackDate.STARTED))
                viewModel.onEvent(TrackingSheetEvent.DatePicked(utcMillis = DAY * 5))
                advanceUntilIdle()

                assertEquals(DAY * 5, repository.getTracking(key).single().startedReadingDate)

                viewModel.onEvent(TrackingSheetEvent.DateSuggestionUsed(syncId = 1, date = TrackDate.STARTED))
                advanceUntilIdle()

                assertEquals(DAY * 2 + HOUR, repository.getTracking(key).single().startedReadingDate)

                viewModel.onEvent(TrackingSheetEvent.DateRemoved(syncId = 1, date = TrackDate.STARTED))
                advanceUntilIdle()

                assertEquals(0L, repository.getTracking(key).single().startedReadingDate)
            }
        }

    @Test
    fun `remove unlinks locally and from the tracker when asked`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                linked(this)
                val viewModel = viewModel()

                advanceUntilIdle()

                viewModel.onEvent(TrackingSheetEvent.RemoveClicked(1))
                assertEquals(TrackingDialog.Remove(1), viewModel.state.value.dialog)
                viewModel.onEvent(TrackingSheetEvent.RemoveConfirmed(isAlsoFromService = true))
                advanceUntilIdle()

                assertTrue(repository.getTracking(key).isEmpty())
                assertEquals(1, tracker.removed.size)
                assertEquals(0, viewModel.state.value.linkedCount)
            }
        }

    @Test
    fun `a failed edit marks the tracker, shows a message and keeps the entry`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                linked(this)
                val viewModel = viewModel()

                advanceUntilIdle()
                tracker.failure = TrackerException.Unauthorized(1)

                viewModel.onEvent(TrackingSheetEvent.ScoreClicked(1))
                viewModel.onEvent(TrackingSheetEvent.ScorePicked(9))
                advanceUntilIdle()

                val state = viewModel.state.value

                assertEquals(TrackingMessage.Failed("Alpha", TrackingError.UNAUTHORIZED), state.message)
                assertEquals(setOf(1), state.failed)
                assertTrue(state.busy.isEmpty())
                assertEquals(0f, repository.getTracking(key).single().score)

                viewModel.onEvent(TrackingSheetEvent.MessageShown)
                assertNull(viewModel.state.value.message)
            }
        }

    @Test
    fun `an enhanced tracker matches the work on its server`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                server.logIn()
                sources.classNames = mapOf(key.sourceId to FakeEnhancedTracker.SOURCE_CLASS)
                val viewModel = viewModel()

                advanceUntilIdle()

                viewModel.onEvent(TrackingSheetEvent.AddClicked(6))
                advanceUntilIdle()

                assertEquals(TrackingMessage.NoMatch, viewModel.state.value.message)

                server.match = FakeTracker.result(6, "Blue Period")
                viewModel.onEvent(TrackingSheetEvent.AddClicked(6))
                advanceUntilIdle()

                assertEquals("Blue Period", repository.getTracking(key).single().title)
                assertNull(viewModel.state.value.search)
            }
        }

    private suspend fun linked(fixture: TrackingFixture): Track {
        val track = FakeTracker.result(1, "Blue Period").track.copy(libraryId = FakeTracker.LIBRARY_ID)

        fixture.tracking.save(fixture.key, track)

        return track
    }

    private companion object {
        const val HOUR = 3_600_000L
        const val DAY = 24 * HOUR
    }
}
