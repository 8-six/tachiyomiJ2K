package eu.kanade.tachiyomi.feature.manga.state

import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.data.WorkCustomCover
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/** The covers under the full cover: a pick is the work's cover at once. */
@OptIn(ExperimentalCoroutinesApi::class)
class EntryCoverSwitchTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val EntryViewModel.offers: EntryCoverOffers
        get() = state.value.coverOffers

    @Test
    fun `opening the cover lists what the trackers have by volume and asks once`() =
        runPage {
            metadata.found = EntryLookup(covers = listOf(cover("b", volume = "2"), cover("a", volume = "1")))
            val viewModel = opened()

            viewModel.onEditEvent(EntryCoverEvent.Opened)
            settle()

            assertEquals(listOf("a", "b"), viewModel.offers.covers.map { it.url })
            assertEquals(1, metadata.lookups)
        }

    @Test
    fun `a picked cover is stored at once and keeps the other edits`() =
        runPage {
            metadata.coverBytes = PICTURE
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.Opened)
            settle()
            viewModel.onEditEvent(
                EntryEditEvent.Saved(checkNotNull(viewModel.state.value.edit).current.copy(title = "Ao")),
            )
            settle()
            viewModel.onEditEvent(EntryCoverEvent.Picked("a"))

            assertEquals("a", viewModel.offers.loadingUrl)

            settle()

            assertArrayEquals(PICTURE, editing.custom.cover(key))
            assertEquals("Ao", editing.custom.info(key)?.title)
            assertEquals("a", viewModel.offers.pickedUrl)
            assertNull(viewModel.offers.loadingUrl)
        }

    @Test
    fun `the source's cover comes back`() =
        runPage {
            metadata.coverBytes = PICTURE
            val viewModel = opened()

            viewModel.onEditEvent(EntryCoverEvent.Picked("a"))
            settle()
            viewModel.onEditEvent(EntryCoverEvent.Restored)
            settle()

            assertNull(editing.custom.cover(key))
            assertNull(viewModel.offers.pickedUrl)
            assertNull(
                viewModel.state.value.header.cover
                    ?.customRevision,
            )
        }

    @Test
    fun `the last pick wins over a slower one`() =
        runPage {
            val slow = CompletableDeferred<CoverChange>()

            metadata.slowCovers["slow"] = slow
            metadata.coverBytes = PICTURE
            val viewModel = opened()

            viewModel.onEditEvent(EntryCoverEvent.Picked("slow"))
            settle()
            viewModel.onEditEvent(EntryCoverEvent.Picked("a"))
            settle()
            slow.complete(CoverChange.Replace(byteArrayOf(9)))
            settle()

            assertArrayEquals(PICTURE, editing.custom.cover(key))
            assertEquals("a", viewModel.offers.pickedUrl)
        }

    @Test
    fun `a cover that can't be loaded or stored says so and changes nothing`() =
        runPage {
            val viewModel = opened()

            viewModel.onEditEvent(EntryCoverEvent.Picked("a"))
            settle()

            assertEquals(CoverProblem.NOT_LOADED, viewModel.offers.problem)

            metadata.coverBytes = ByteArray(WorkCustomCover.MAX_BYTES + 1)
            viewModel.onEditEvent(EntryCoverEvent.Picked("a"))
            settle()

            assertEquals(CoverProblem.TOO_LARGE, viewModel.offers.problem)
            assertNull(editing.custom.cover(key))
        }

    @Test
    fun `a pick is kept when the page closes before the cover arrives`() =
        runPage {
            metadata.coverBytes = PICTURE
            metadata.coverGate = CompletableDeferred()
            val viewModel = opened()

            viewModel.onEditEvent(EntryCoverEvent.Picked("a"))
            settle()
            viewModel.viewModelScope.cancel()
            metadata.coverGate?.complete(Unit)
            settle()

            assertArrayEquals(PICTURE, editing.custom.cover(key))
        }

    private fun cover(
        url: String,
        volume: String,
    ) = EntryCoverChoice(url = url, service = "AniList", type = "volume", index = volume)

    private fun runPage(block: suspend PageScope.() -> Unit) =
        runTest(main.testDispatcher) {
            val test = this

            withFixture(test) {
                markInitialized()
                PageScope(fixture = this, test = test).block()
            }
        }

    private class PageScope(
        private val fixture: EntryFixture,
        private val test: TestScope,
    ) {
        val key = fixture.key
        val metadata = fixture.metadata
        val editing = fixture.editing

        fun opened(): EntryViewModel =
            fixture.viewModel().also { viewModel ->
                viewModel.onEditEvent(EntryCoverEvent.Opened)
                settle()
            }

        fun settle() {
            test.advanceUntilIdle()
        }
    }

    private companion object {
        val PICTURE = byteArrayOf(1, 2, 3)
    }
}
