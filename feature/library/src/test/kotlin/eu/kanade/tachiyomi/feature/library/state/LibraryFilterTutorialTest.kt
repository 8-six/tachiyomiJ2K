package eu.kanade.tachiyomi.feature.library.state

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibraryFilterTutorialTest {
    @Test
    fun `the filter tutorial starts unshown and dismissing it marks it shown`() {
        val initial = LibraryUiState()

        assertFalse(initial.isFilterTutorialShown)

        val dismissed = initial.reduce(LibraryEvent.FilterTutorialDismissed)

        assertTrue(dismissed.isFilterTutorialShown)
    }
}
