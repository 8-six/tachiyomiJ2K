package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import kotlin.coroutines.CoroutineContext

/** The chapter list is built off the main thread; these hold that work back to see the order it lands in. */
@OptIn(ExperimentalCoroutinesApi::class)
class EntryListOrderTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private class HeldDispatcher : CoroutineDispatcher() {
        private val held = mutableListOf<Runnable>()

        val size: Int
            get() = held.size

        override fun dispatch(
            context: CoroutineContext,
            block: Runnable,
        ) {
            held += block
        }

        // Newest first: the order that would let an old list overwrite a new one.
        fun release() {
            held.reversed().also { held.clear() }.forEach(Runnable::run)
        }

        fun releaseAll(scope: TestScope) {
            while (size > 0) {
                release()
                scope.advanceUntilIdle()
            }
        }
    }

    @Test
    fun `a list asked for later is never replaced by an earlier one`() =
        runTest(main.testDispatcher) {
            val scope = this

            withFixture(scope) {
                markInitialized()
                insertChapter(StoredChapter(path = "/1", title = "Chapter 1", sourceOrder = 0L))
                val builds = HeldDispatcher()
                val viewModel = viewModel(buildDispatcher = builds)

                insertChapter(StoredChapter(path = "/2", title = "Chapter 2", sourceOrder = 1L))
                viewModel.onEvent(EntryEvent.Resumed)
                advanceUntilIdle()

                // The second read waits for the first list instead of racing it.
                assertEquals(1, builds.size)
                builds.releaseAll(scope)

                assertEquals(
                    setOf("/1", "/2"),
                    viewModel.state.value.chapters
                        .map { it.path }
                        .toSet(),
                )
            }
        }
}
