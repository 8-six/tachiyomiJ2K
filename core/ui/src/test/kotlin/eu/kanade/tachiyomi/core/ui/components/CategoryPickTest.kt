package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.ui.state.ToggleableState
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryPickTest {
    @Test
    fun `a partly checked row cycles through checked and unchecked back to partly`() {
        val initial = ToggleableState.Indeterminate
        val cycle =
            generateSequence(initial) { current -> nextPickState(current = current, initial = initial) }
                .take(4)
                .toList()

        assertEquals(
            listOf(initial, ToggleableState.On, ToggleableState.Off, ToggleableState.Indeterminate),
            cycle,
        )
        assertEquals(ToggleableState.On, nextPickState(current = ToggleableState.Off, initial = ToggleableState.Off))
    }
}
