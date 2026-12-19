package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.browse.BrowseGrouping
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BrowseReducerTest {
    @Test
    fun `the query and the grouping live in the state`() {
        val state =
            BrowseUiState(isLoading = false)
                .reduce(BrowseEvent.QueryChanged("dex"))
                .reduce(BrowseEvent.GroupingToggled)

        assertEquals("dex", state.query)
        assertEquals(BrowseGrouping.REPOSITORY, state.grouping)
        assertEquals(BrowseGrouping.LANGUAGE, state.reduce(BrowseEvent.GroupingToggled).grouping)
    }

    @Test
    fun `retry goes back to loading`() {
        val state = BrowseUiState(isLoading = false, hasError = true).reduce(BrowseEvent.Retried)

        assertTrue(state.isLoading)
        assertFalse(state.hasError)
    }

    @Test
    fun `preference events leave the state to the stored values`() {
        val state = BrowseUiState(isLoading = false)

        assertSame(state, state.reduce(BrowseEvent.PinToggled(MANGADEX.id)))
        assertSame(state, state.reduce(BrowseEvent.SourceHidden(MANGADEX.id)))
    }

    @Test
    fun `the filter query and notice live in the state`() {
        val state =
            SourcesFilterUiState(notice = SourcesToggleNotice(isEnabled = true, count = 2))
                .reduce(SourcesFilterEvent.QueryChanged("dex"))
                .reduce(SourcesFilterEvent.NoticeShown)

        assertEquals("dex", state.query)
        assertNull(state.notice)
    }
}
