package eu.kanade.tachiyomi.feature.browse.state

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
        assertTrue(state.isGroupedByRepository)
        assertFalse(state.reduce(BrowseEvent.GroupingToggled).isGroupedByRepository)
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

    @Test
    fun `a language opens and closes in the list`() {
        val open = SourcesFilterUiState().reduce(SourcesFilterEvent.LanguageFolded(language = "en", isOpen = true))

        assertEquals(setOf("en"), open.openLanguages)
        assertEquals(
            emptySet<String>(),
            open.reduce(SourcesFilterEvent.LanguageFolded(language = "en", isOpen = false)).openLanguages,
        )
    }

    @Test
    fun `closing the search of the filter clears it`() {
        val searching =
            SourcesFilterUiState()
                .reduce(SourcesFilterEvent.SearchOpened)
                .reduce(SourcesFilterEvent.QueryChanged("dex"))

        assertTrue(searching.isSearchOpen)
        assertEquals(SourcesFilterUiState(), searching.reduce(SourcesFilterEvent.SearchClosed))
    }
}
