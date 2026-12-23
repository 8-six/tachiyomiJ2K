package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.core.track.TrackerException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class TrackingSheetRefreshTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `opening the sheet refreshes the linked trackers and shows what they say`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                browser.logIn()
                link(this)
                refresher.onRefresh = { tracking.save(key, stored(this).copy(lastChapterRead = 7f)) }
                val viewModel = viewModel()

                advanceUntilIdle()
                assertTrue(refresher.refreshed.isEmpty())

                viewModel.onEvent(TrackingSheetEvent.Opened)
                advanceUntilIdle()

                // The browser tracker is logged in but links nothing.
                assertEquals(listOf(1), refresher.refreshed)
                assertEquals(1, refresher.detailSyncs)
                assertEquals(7, chapters(viewModel))
                assertFalse(viewModel.state.value.isRefreshing)
            }
        }

    @Test
    fun `coming back from the browser refreshes only its tracker`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                browser.logIn()
                link(this)
                link(this, syncId = 2)
                val viewModel = viewModel()

                viewModel.onEvent(TrackingSheetEvent.BrowserReturned(2))
                advanceUntilIdle()

                assertEquals(listOf(2), refresher.refreshed)
            }
        }

    @Test
    fun `offline, only a refresh the user asked for says so`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                link(this)
                refresher.isOnline = false
                val viewModel = viewModel()

                viewModel.onEvent(TrackingSheetEvent.Opened)
                advanceUntilIdle()
                assertNull(viewModel.state.value.message)

                viewModel.onEvent(TrackingSheetEvent.RefreshClicked)
                advanceUntilIdle()

                assertEquals(TrackingMessage.Offline, viewModel.state.value.message)
                assertTrue(refresher.refreshed.isEmpty())
            }
        }

    @Test
    fun `a failed refresh marks its tracker and the button works again`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                link(this)
                refresher.onRefresh = { syncId -> throw TrackerException.Unauthorized(syncId) }
                val viewModel = viewModel()

                viewModel.onEvent(TrackingSheetEvent.RefreshClicked)
                advanceUntilIdle()

                val state = viewModel.state.value

                assertEquals(setOf(1), state.failed)
                assertEquals(TrackingMessage.Failed("Alpha", TrackingError.UNAUTHORIZED), state.message)
                assertFalse(state.isRefreshing)
                assertTrue(state.busy.isEmpty())
            }
        }

    @Test
    fun `an edit made during a refresh starts from what the refresh read`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                link(this)
                refresher.gate = CompletableDeferred()
                refresher.onRefresh = { tracking.save(key, stored(this).copy(lastChapterRead = 7f)) }
                val viewModel = viewModel()

                viewModel.onEvent(TrackingSheetEvent.Opened)
                advanceUntilIdle()
                assertTrue(viewModel.state.value.isRefreshing)

                viewModel.onEvent(TrackingSheetEvent.ScoreClicked(1))
                viewModel.onEvent(TrackingSheetEvent.ScorePicked(9))
                advanceUntilIdle()
                assertTrue(tracker.updates.isEmpty())

                refresher.gate?.complete(Unit)
                advanceUntilIdle()

                assertEquals(9f, stored(this).score)
                assertEquals(7f, stored(this).lastChapterRead)
            }
        }

    @Test
    fun `quick steps show at once and send only the last chapter`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                link(this)
                val viewModel = viewModel()

                advanceUntilIdle()
                viewModel.onEvent(TrackingSheetEvent.EditorToggled(isOpen = true))
                repeat(3) { viewModel.onEvent(TrackingSheetEvent.ChaptersStepped(syncId = 1, delta = 1)) }

                assertEquals(3, chapters(viewModel))
                advanceUntilIdle()

                assertEquals(listOf(3f), tracker.updates.map { it.lastChapterRead })
                assertEquals(3f, stored(this).lastChapterRead)
                assertTrue(viewModel.state.value.isEditing)

                // 10 is the total, and nothing goes under 0.
                repeat(12) { viewModel.onEvent(TrackingSheetEvent.ChaptersStepped(syncId = 1, delta = 1)) }
                assertEquals(10, chapters(viewModel))
                repeat(12) { viewModel.onEvent(TrackingSheetEvent.ChaptersStepped(syncId = 1, delta = -1)) }
                assertEquals(0, chapters(viewModel))
                advanceUntilIdle()

                assertEquals(0f, stored(this).lastChapterRead)
            }
        }

    @Test
    fun `a failed step shows the tracker's own chapter again`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                tracker.logIn()
                link(this)
                val viewModel = viewModel()

                advanceUntilIdle()
                tracker.failure = TrackerException.Http(syncId = 1, code = 500)
                viewModel.onEvent(TrackingSheetEvent.ChaptersStepped(syncId = 1, delta = 1))
                assertEquals(1, chapters(viewModel))
                advanceUntilIdle()

                assertEquals(0, chapters(viewModel))
                assertEquals(setOf(1), viewModel.state.value.failed)
            }
        }

    private suspend fun link(
        fixture: TrackingFixture,
        syncId: Int = 1,
    ) {
        fixture.tracking.save(fixture.key, FakeTracker.result(syncId, "Blue Period").track)
    }

    private suspend fun stored(fixture: TrackingFixture) = fixture.tracking.tracks(fixture.key).first()

    private fun chapters(viewModel: TrackingSheetViewModel): Int? =
        viewModel.state.value
            .item(1)
            ?.entry
            ?.lastChapterRead
}
