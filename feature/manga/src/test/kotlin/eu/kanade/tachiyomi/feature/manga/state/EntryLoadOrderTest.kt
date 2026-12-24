package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/** The order a work opened from a source is fetched in, with a source that answers when the test lets it. */
@OptIn(ExperimentalCoroutinesApi::class)
class EntryLoadOrderTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `the chapters are asked for first and shown while the details are still coming`() =
        runTest(main.testDispatcher) {
            withSlowSource(this) { viewModel, details, chapters ->
                assertEquals(listOf("chapters", "details"), source.requests)

                chapters.complete(Unit)
                advanceUntilIdle()

                assertEquals(1, viewModel.state.value.chapters.size)
                assertFalse(viewModel.state.value.isAwaitingChapters)
                assertTrue(viewModel.state.value.isRefreshing)
                details.complete(Unit)
                advanceUntilIdle()
                assertFalse(viewModel.state.value.isRefreshing)
            }
        }

    @Test
    fun `the page awaits its chapters until they come, whatever the details did`() =
        runTest(main.testDispatcher) {
            withSlowSource(this) { viewModel, details, chapters ->
                details.complete(Unit)
                advanceUntilIdle()

                assertTrue(viewModel.state.value.isAwaitingChapters)
                chapters.complete(Unit)
                advanceUntilIdle()
                assertFalse(viewModel.state.value.isAwaitingChapters)
            }
        }

    @Test
    fun `the page's own first fetch shows no indicator, a pull during it does`() =
        runTest(main.testDispatcher) {
            withSlowSource(this) { viewModel, _, _ ->
                assertFalse(viewModel.state.value.isRefreshIndicatorShown)

                viewModel.onWorkEvent(EntryWorkEvent.Refreshed)

                assertTrue(viewModel.state.value.isRefreshIndicatorShown)
                assertEquals(listOf("chapters", "details"), source.requests)
            }
        }

    @Test
    fun `chapters that fail end the wait and say why`() =
        runTest(main.testDispatcher) {
            withSlowSource(this) { viewModel, details, chapters ->
                chapters.completeExceptionally(IllegalStateException("HTTP error 503: Unavailable"))
                details.complete(Unit)
                advanceUntilIdle()

                assertFalse(viewModel.state.value.isAwaitingChapters)
                assertEquals(
                    EntryMessage.RefreshFailed(reason = "Unavailable", hasWebView = true),
                    viewModel.state.value.message,
                )
            }
        }

    @Test
    fun `details that fail keep the chapters that came`() =
        runTest(main.testDispatcher) {
            withSlowSource(this) { viewModel, details, chapters ->
                chapters.complete(Unit)
                details.completeExceptionally(IllegalStateException("broken page"))
                advanceUntilIdle()

                assertEquals(1, viewModel.state.value.chapters.size)
                assertEquals(
                    EntryMessage.RefreshFailed(reason = "broken page", hasWebView = true),
                    viewModel.state.value.message,
                )
            }
        }

    @Test
    fun `a source that answers both at once is asked once`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                source.isTogether = true
                source.chapters = listOf(SourceChapter(path = "/1", title = "Chapter 1", chapterNumber = 1.0))

                val viewModel = viewModel()

                advanceUntilIdle()

                assertEquals(listOf("together"), source.requests)
                assertEquals(1, viewModel.state.value.chapters.size)
                assertEquals(null, viewModel.state.value.message)
            }
        }

    private suspend fun withSlowSource(
        scope: TestScope,
        block: suspend EntryFixture.(EntryViewModel, CompletableDeferred<Unit>, CompletableDeferred<Unit>) -> Unit,
    ) = withFixture(scope) {
        val details = CompletableDeferred<Unit>()
        val chapters = CompletableDeferred<Unit>()

        source.detailsGate = details
        source.chaptersGate = chapters
        source.chapters = listOf(SourceChapter(path = "/1", title = "Chapter 1", chapterNumber = 1.0))

        block(viewModel(), details, chapters)
    }
}
