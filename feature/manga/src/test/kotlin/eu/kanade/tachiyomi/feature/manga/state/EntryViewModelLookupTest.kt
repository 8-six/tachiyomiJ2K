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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/** The editor beside services that are slow, fail or answer late: they never hold it back. */
@OptIn(ExperimentalCoroutinesApi::class)
class EntryViewModelLookupTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `the editor saves while the services have not answered`() =
        runEditor {
            metadata.lookupGate = CompletableDeferred()
            val viewModel = opened()

            assertNull(edit(viewModel).lookup)

            viewModel.onEditEvent(EntryEditEvent.Saved(edit(viewModel).current.copy(title = "Ao")))
            settle()

            assertNull(viewModel.state.value.edit)
            assertEquals("Ao", viewModel.state.value.title)

            // The late answer finds no editor and opens none.
            metadata.lookupGate?.complete(Unit)
            settle()

            assertNull(viewModel.state.value.edit)
        }

    @Test
    fun `a failed service is named and asked again on retry`() =
        runEditor {
            metadata.found = EntryLookup(failures = listOf("MangaBaka"))
            val viewModel = opened()

            assertEquals(listOf("MangaBaka"), edit(viewModel).lookup?.failures)

            metadata.found = EntryLookup(fields = EntryLookupFields(title = "Blue Period"))
            viewModel.onEditEvent(EntryEditEvent.LookupRetried)

            assertNull(edit(viewModel).lookup)

            settle()

            assertEquals(2, metadata.lookups)
            assertEquals("Blue Period", edit(viewModel).lookup?.run { fields.title })
        }

    @Test
    fun `an offered cover waits for save`() =
        runEditor {
            metadata.coverBytes = PICTURE
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.CoverChosen("cover://1"))

            assertEquals("cover://1", edit(viewModel).loadingCoverUrl)

            settle()

            assertEquals("cover://1", edit(viewModel).pickedCoverUrl)
            assertFalse(edit(viewModel).isCoverLoading)
            assertNull(editing.custom.cover(key))

            viewModel.onEditEvent(EntryEditEvent.Saved(edit(viewModel).current))
            settle()

            assertArrayEquals(PICTURE, editing.custom.cover(key))
        }

    @Test
    fun `a cover that can't be loaded says so and keeps the rest`() =
        runEditor {
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.CoverChosen("cover://1"))
            settle()

            assertEquals(CoverProblem.NOT_LOADED, edit(viewModel).coverProblem)
            assertEquals(CoverChange.Keep, edit(viewModel).cover)
            assertFalse(edit(viewModel).isCoverLoading)
        }

    @Test
    fun `a picked file wins over a cover still loading`() =
        runEditor {
            files["content://mine"] = CoverFile.Read(byteArrayOf(7))
            metadata.coverBytes = PICTURE
            metadata.coverGate = CompletableDeferred()
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.CoverChosen("cover://1"))
            settle()
            viewModel.onEditEvent(EntryEditEvent.CoverPicked("content://mine"))
            settle()
            viewModel.onEditEvent(EntryEditEvent.CoverUsedWhole)
            metadata.coverGate?.complete(Unit)
            settle()

            val cover = assertInstanceOf(CoverChange.Replace::class.java, edit(viewModel).cover)

            assertArrayEquals(byteArrayOf(7), cover.bytes)
            assertNull(edit(viewModel).pickedCoverUrl)
        }

    @Test
    fun `saving while a cover loads saves the fields at once and the cover when it arrives`() =
        runEditor {
            metadata.coverBytes = PICTURE
            metadata.coverGate = CompletableDeferred()
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.CoverChosen("cover://1"))
            settle()
            viewModel.onEditEvent(EntryEditEvent.Saved(edit(viewModel).current.copy(title = "Ao")))
            settle()

            assertNull(viewModel.state.value.edit)
            assertEquals("Ao", viewModel.state.value.title)
            assertNull(editing.custom.cover(key))

            metadata.coverGate?.complete(Unit)
            settle()

            assertArrayEquals(PICTURE, editing.custom.cover(key))
            assertEquals("Ao", viewModel.state.value.title)
        }

    @Test
    fun `a cover saved while it loads is kept when the page closes first`() =
        runEditor {
            metadata.coverBytes = PICTURE
            metadata.coverGate = CompletableDeferred()
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.CoverChosen("cover://1"))
            settle()
            viewModel.onEditEvent(EntryEditEvent.Saved(edit(viewModel).current.copy(title = "Ao")))
            settle()
            viewModel.viewModelScope.cancel()
            metadata.coverGate?.complete(Unit)
            settle()

            assertArrayEquals(PICTURE, editing.custom.cover(key))
            assertEquals("Ao", editing.custom.info(key)?.title)
        }

    @Test
    fun `a later save with another cover wins over the one still loading`() =
        runEditor {
            val slow = slowCover("cover://a")
            val viewModel = savedWithCoverLoading("cover://a")

            metadata.coverBytes = OTHER_PICTURE
            reopen(viewModel)
            viewModel.onEditEvent(EntryEditEvent.CoverChosen("cover://b"))
            settle()
            viewModel.onEditEvent(EntryEditEvent.Saved(edit(viewModel).current))
            settle()
            slow.complete(CoverChange.Replace(PICTURE))
            settle()

            assertArrayEquals(OTHER_PICTURE, editing.custom.cover(key))
            assertNull(viewModel.state.value.message)
        }

    @Test
    fun `the last of two covers still loading is the one saved`() =
        runEditor {
            val first = slowCover("cover://a")
            val second = slowCover("cover://b")
            val viewModel = savedWithCoverLoading("cover://a")

            reopen(viewModel)
            viewModel.onEditEvent(EntryEditEvent.CoverChosen("cover://b"))
            settle()
            viewModel.onEditEvent(EntryEditEvent.Saved(edit(viewModel).current))
            settle()
            second.complete(CoverChange.Replace(OTHER_PICTURE))
            settle()
            first.complete(CoverChange.Replace(PICTURE))
            settle()

            assertArrayEquals(OTHER_PICTURE, editing.custom.cover(key))
        }

    @Test
    fun `a later reset of the cover drops the one still loading`() =
        runEditor {
            val slow = slowCover("cover://a")
            val viewModel = savedWithCoverLoading("cover://a")

            reopen(viewModel)
            viewModel.onEditEvent(EntryEditEvent.CoverReset)
            viewModel.onEditEvent(EntryEditEvent.Saved(edit(viewModel).current))
            settle()
            slow.complete(CoverChange.Replace(PICTURE))
            settle()

            assertNull(editing.custom.cover(key))
            assertNull(viewModel.state.value.message)
        }

    @Test
    fun `a later save of the fields keeps the cover still loading and its own fields`() =
        runEditor {
            val slow = slowCover("cover://a")
            val viewModel = savedWithCoverLoading("cover://a")

            reopen(viewModel)
            viewModel.onEditEvent(EntryEditEvent.Saved(edit(viewModel).current.copy(title = "Ao")))
            settle()
            slow.complete(CoverChange.Replace(PICTURE))
            settle()

            assertArrayEquals(PICTURE, editing.custom.cover(key))
            assertEquals("Ao", editing.custom.info(key)?.title)
        }

    @Test
    fun `the framed part of a picked picture is the cover to save`() =
        runEditor {
            files["content://mine"] = CoverFile.Read(PICTURE)
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.CoverPicked("content://mine"))
            settle()

            assertEquals(CoverChange.Keep, edit(viewModel).cover)

            viewModel.onEditEvent(EntryEditEvent.CoverFramed(OTHER_PICTURE))
            viewModel.onEditEvent(EntryEditEvent.Saved(edit(viewModel).current))
            settle()

            assertArrayEquals(OTHER_PICTURE, editing.custom.cover(key))
        }

    @Test
    fun `a picked picture used whole is saved untouched`() =
        runEditor {
            files["content://mine"] = CoverFile.Read(PICTURE)
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.CoverPicked("content://mine"))
            settle()
            viewModel.onEditEvent(EntryEditEvent.CoverUsedWhole)
            viewModel.onEditEvent(EntryEditEvent.Saved(edit(viewModel).current))
            settle()

            assertArrayEquals(PICTURE, editing.custom.cover(key))
        }

    @Test
    fun `a photo over the limit is framed and its part saved`() =
        runEditor {
            files["content://photo"] = CoverFile.Read(ByteArray(WorkCustomCover.MAX_BYTES + 1))
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.CoverPicked("content://photo"))
            settle()

            assertNull(edit(viewModel).coverProblem)
            assertEquals(WorkCustomCover.MAX_BYTES + 1, edit(viewModel).framing?.run { bytes.size })

            viewModel.onEditEvent(EntryEditEvent.CoverFramed(OTHER_PICTURE))
            viewModel.onEditEvent(EntryEditEvent.Saved(edit(viewModel).current))
            settle()

            assertArrayEquals(OTHER_PICTURE, editing.custom.cover(key))
        }

    @Test
    fun `leaving the frame keeps the cover there was`() =
        runEditor {
            files["content://mine"] = CoverFile.Read(PICTURE)
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.CoverPicked("content://mine"))
            settle()
            viewModel.onEditEvent(EntryEditEvent.CoverFrameCancelled)

            assertNull(edit(viewModel).framing)
            assertEquals(CoverChange.Keep, edit(viewModel).cover)
        }

    @Test
    fun `going back to the own cover keeps a picked picture and drops the offered one`() =
        runEditor {
            files["content://mine"] = CoverFile.Read(PICTURE)
            metadata.coverBytes = OTHER_PICTURE
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.CoverPicked("content://mine"))
            settle()
            viewModel.onEditEvent(EntryEditEvent.CoverUsedWhole)
            viewModel.onEditEvent(EntryEditEvent.CoverChosen("cover://1"))
            settle()

            assertEquals("cover://1", edit(viewModel).offeredCoverUrl)

            viewModel.onEditEvent(EntryEditEvent.CoverKept)

            assertNull(edit(viewModel).offeredCoverUrl)

            viewModel.onEditEvent(EntryEditEvent.Saved(edit(viewModel).current))
            settle()

            assertArrayEquals(PICTURE, editing.custom.cover(key))
        }

    @Test
    fun `framing a cover still loading drops the whole one`() =
        runEditor {
            val slow = slowCover("cover://a")
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.CoverChosen("cover://a"))
            settle()
            viewModel.onEditEvent(EntryEditEvent.CoverFramed(OTHER_PICTURE))
            slow.complete(CoverChange.Replace(PICTURE))
            settle()
            viewModel.onEditEvent(EntryEditEvent.Saved(edit(viewModel).current))
            settle()

            assertArrayEquals(OTHER_PICTURE, editing.custom.cover(key))
        }

    @Test
    fun `a framed picture over the limit is refused`() =
        runEditor {
            files["content://mine"] = CoverFile.Read(PICTURE)
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.CoverPicked("content://mine"))
            settle()
            viewModel.onEditEvent(EntryEditEvent.CoverFramed(ByteArray(WorkCustomCover.MAX_BYTES + 1)))

            assertEquals(CoverProblem.TOO_LARGE, edit(viewModel).coverProblem)
            assertEquals(CoverChange.Keep, edit(viewModel).cover)
        }

    @Test
    fun `closing the page drops a cover that was not saved`() =
        runEditor {
            metadata.coverBytes = PICTURE
            metadata.coverGate = CompletableDeferred()
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.CoverChosen("cover://1"))
            settle()
            viewModel.viewModelScope.cancel()
            metadata.coverGate?.complete(Unit)
            settle()

            assertNull(editing.custom.cover(key))
            assertEquals(0, metadata.coversAnswered)
        }

    @Test
    fun `a cover that fails after the save is reported`() =
        runEditor {
            metadata.coverGate = CompletableDeferred()
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.CoverChosen("cover://1"))
            settle()
            viewModel.onEditEvent(EntryEditEvent.Saved(edit(viewModel).current.copy(title = "Ao")))
            settle()
            metadata.coverGate?.complete(Unit)
            settle()

            assertEquals(EntryMessage.CoverNotSaved, viewModel.state.value.message)
            assertEquals("Ao", viewModel.state.value.title)
        }

    @Test
    fun `dismissing drops the cover that was loading`() =
        runEditor {
            metadata.coverBytes = PICTURE
            metadata.coverGate = CompletableDeferred()
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.CoverChosen("cover://1"))
            settle()
            viewModel.onEditEvent(EntryEditEvent.Dismissed)
            metadata.coverGate?.complete(Unit)
            settle()

            assertNull(viewModel.state.value.edit)
            assertNull(viewModel.state.value.message)
            assertNull(editing.custom.cover(key))
        }

    @Test
    fun `a pasted cover opens the editor with it and saves nothing yet`() =
        runEditor {
            files["content://clip"] = CoverFile.Read(PICTURE)
            val viewModel = viewModel()

            viewModel.onEditEvent(EntryEditEvent.OpenedWithCover("content://clip"))
            settle()

            assertArrayEquals(PICTURE, edit(viewModel).framing?.bytes)

            viewModel.onEditEvent(EntryEditEvent.CoverUsedWhole)

            assertNull(edit(viewModel).framing)
            assertInstanceOf(CoverChange.Replace::class.java, edit(viewModel).cover)
            assertNull(editing.custom.cover(key))
        }

    @Test
    fun `a field put back to the source value is no edit any more`() =
        runEditor {
            val viewModel = opened()

            viewModel.onEditEvent(EntryEditEvent.Saved(edit(viewModel).current.copy(title = "Ao", artist = "Me")))
            settle()

            assertEquals("Ao", editing.custom.info(key)?.title)

            viewModel.onEditEvent(EntryEditEvent.Opened)
            settle()
            viewModel.onEditEvent(EntryEditEvent.Saved(edit(viewModel).current.copy(title = "Blue Period")))
            settle()

            assertNull(editing.custom.info(key)?.title)
            assertEquals("Me", editing.custom.info(key)?.artist)
            assertEquals("Blue Period", viewModel.state.value.title)
        }

    @Test
    fun `a tracking refresh shows progress and a failed one says so`() =
        runEditor {
            metadata.isRefreshing = false
            val viewModel = viewModel()

            viewModel.onWorkEvent(EntryTrackingEvent.Refreshed)
            viewModel.onWorkEvent(EntryTrackingEvent.Refreshed)

            assertTrue(viewModel.state.value.isAskingTrackers)

            settle()

            assertFalse(viewModel.state.value.isAskingTrackers)
            assertEquals(listOf(key), metadata.refreshed)
            assertEquals(EntryMessage.TrackingRefreshFailed, viewModel.state.value.message)
        }

    @Test
    fun `the preferred service is offered, saved and marked the next time`() =
        runEditor {
            metadata.services = listOf(EntryDetailsService(id = 2, name = "AniList"))
            val viewModel = viewModel()

            viewModel.onWorkEvent(EntryTrackingEvent.PreferredServiceRequested)
            settle()

            assertEquals(EntryServicePick(metadata.services, selected = 0), viewModel.state.value.servicePick)

            viewModel.onWorkEvent(EntryTrackingEvent.PreferredServicePicked(2))
            settle()

            assertNull(viewModel.state.value.servicePick)

            viewModel.onWorkEvent(EntryTrackingEvent.PreferredServiceRequested)
            settle()

            assertEquals(
                2,
                viewModel.state.value.servicePick
                    ?.selected,
            )
        }

    @Test
    fun `syncing the details says how it went`() =
        runEditor {
            val viewModel = viewModel()

            viewModel.onWorkEvent(EntryTrackingEvent.DetailsSyncRequested)
            settle()

            assertEquals(EntryMessage.DetailsSynced(EntrySyncResult.SYNCED), viewModel.state.value.message)
        }

    private fun edit(viewModel: EntryViewModel): WorkEditState = checkNotNull(viewModel.state.value.edit)

    private fun runEditor(block: suspend EditorScope.() -> Unit) =
        runTest(main.testDispatcher) {
            val test = this

            withFixture(test) {
                markInitialized()
                EditorScope(fixture = this, test = test).block()
            }
        }

    private class EditorScope(
        private val fixture: EntryFixture,
        private val test: TestScope,
    ) {
        val key = fixture.key
        val metadata = fixture.metadata
        val editing = fixture.editing
        val files = fixture.files

        fun viewModel(): EntryViewModel = fixture.viewModel()

        fun opened(): EntryViewModel =
            viewModel().also { viewModel ->
                viewModel.onEditEvent(EntryEditEvent.Opened)
                settle()
            }

        fun reopen(viewModel: EntryViewModel) {
            viewModel.onEditEvent(EntryEditEvent.Opened)
            settle()
        }

        fun slowCover(url: String): CompletableDeferred<CoverChange> =
            CompletableDeferred<CoverChange>().also { slow -> metadata.slowCovers[url] = slow }

        /** The editor closed by a save while the cover at [url] was still loading. */
        fun savedWithCoverLoading(url: String): EntryViewModel =
            opened().also { viewModel ->
                viewModel.onEditEvent(EntryEditEvent.CoverChosen(url))
                settle()
                viewModel.onEditEvent(EntryEditEvent.Saved(checkNotNull(viewModel.state.value.edit).current))
                settle()
            }

        fun settle() {
            test.advanceUntilIdle()
        }
    }

    private companion object {
        val PICTURE = byteArrayOf(1, 2, 3)
        val OTHER_PICTURE = byteArrayOf(9, 8)
    }
}
