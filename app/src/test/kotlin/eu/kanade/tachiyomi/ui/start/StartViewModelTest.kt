package eu.kanade.tachiyomi.ui.start

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class StartViewModelTest {
    @Test
    fun `clicking a section selects it`() {
        val state = StartUiState().reduce(StartEvent.SectionClicked(StartSection.Browse))

        assertEquals(StartSection.Browse, state.selected)
    }

    @Test
    fun `clicking the selected section clears the selection`() {
        val state = StartUiState(selected = StartSection.Browse).reduce(StartEvent.SectionClicked(StartSection.Browse))

        assertNull(state.selected)
    }

    @Test
    fun `the view model exposes the reduced state`() {
        val viewModel = StartViewModel()

        viewModel.onEvent(StartEvent.SectionClicked(StartSection.History))

        assertEquals(StartSection.History, viewModel.state.value.selected)
        assertEquals(StartSection.entries, viewModel.state.value.sections)
    }
}
