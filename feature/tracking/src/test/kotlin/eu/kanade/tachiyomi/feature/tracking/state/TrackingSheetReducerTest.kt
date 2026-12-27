package eu.kanade.tachiyomi.feature.tracking.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class TrackingSheetReducerTest {
    private val linked =
        TrackerItem(
            syncId = 1,
            name = "Alpha",
            isLogged = true,
            isEnhanced = false,
            entry =
                TrackedEntry(
                    title = "Blue",
                    url = "",
                    status = null,
                    lastChapterRead = 0,
                    totalChapters = 0,
                    score = null,
                    scoreIndex = 0,
                    startedAt = 0L,
                    finishedAt = 0L,
                    isPrivate = false,
                ),
        )
    private val unlinked = TrackerItem(syncId = 2, name = "Beta", isLogged = true, isEnhanced = false)
    private val state = TrackingSheetUiState(isLoading = false, items = listOf(linked, unlinked))

    @Test
    fun `dialogs open only for a linked tracker`() {
        assertEquals(TrackingDialog.Status(1), state.reduce(TrackingSheetEvent.StatusClicked(1)).dialog)
        assertEquals(TrackingDialog.Score(1), state.reduce(TrackingSheetEvent.ScoreClicked(1)).dialog)
        assertEquals(TrackingDialog.Chapters(1), state.reduce(TrackingSheetEvent.ChaptersClicked(1)).dialog)
        assertEquals(
            TrackingDialog.ReadingDate(1, TrackDate.FINISHED),
            state.reduce(TrackingSheetEvent.DateEditClicked(1, TrackDate.FINISHED)).dialog,
        )
        assertEquals(TrackingDialog.Remove(1), state.reduce(TrackingSheetEvent.RemoveClicked(1)).dialog)
        assertSame(state, state.reduce(TrackingSheetEvent.StatusClicked(2)))
    }

    @Test
    fun `the trackers that don't follow the work are offered`() {
        val loggedOut = TrackerItem(syncId = 3, name = "Gamma", isLogged = false, isEnhanced = false)
        val left = linked.copy(syncId = 4, isLogged = false)
        val mixed = state.copy(items = listOf(linked, unlinked, loggedOut, left))

        assertEquals(listOf(linked), mixed.linked)
        assertEquals(listOf(unlinked, loggedOut, left), mixed.offered)
        assertEquals(loggedOut, mixed.item(3))
    }

    @Test
    fun `opening the sheet closes a dialog left open`() {
        assertNull(state.copy(dialog = TrackingDialog.Score(1)).reduce(TrackingSheetEvent.Opened).dialog)
    }

    @Test
    fun `a pick closes the dialog and the query edits the search`() {
        val open = state.copy(dialog = TrackingDialog.Score(1), search = TrackSearchState(syncId = 1, query = "a"))

        assertNull(open.reduce(TrackingSheetEvent.ScorePicked(3)).dialog)
        assertNull(open.reduce(TrackingSheetEvent.DialogDismissed).dialog)
        assertEquals("ab", open.reduce(TrackingSheetEvent.QueryChanged("ab")).search?.query)
        assertEquals(2, open.reduce(TrackingSheetEvent.ResultSelected(2)).search?.pickedIndex)
        assertNull(open.reduce(TrackingSheetEvent.SearchClosed).search)
        assertEquals(1, state.linkedCount)
    }
}
