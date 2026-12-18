package eu.kanade.tachiyomi.feature.settings.state

import android.os.Looper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class ClearDatabaseViewModelTest {
    private val fake =
        FakeClearDatabaseSources(
            listOf(
                ClearDatabaseSource(id = 1L, name = "beta", works = 2L, isInstalled = true),
                ClearDatabaseSource(id = 2L, name = "Alpha", works = 9L, isInstalled = true),
                ClearDatabaseSource(id = 3L, name = "3", works = 5L, isInstalled = false),
            ),
        )
    private val viewModel = ClearDatabaseViewModel(fake).also { idle() }

    @Test
    fun `loads the sources alphabetically and sorts by most entries`() {
        assertFalse(viewModel.state.value.isLoading)
        assertEquals(listOf(3L, 2L, 1L), ids())

        viewModel.onEvent(ClearDatabaseEvent.Toggle(1L))
        viewModel.onEvent(ClearDatabaseEvent.Sort(ClearDatabaseSort.MOST_ENTRIES))

        assertEquals(listOf(2L, 3L, 1L), ids())
        assertTrue(
            viewModel.state.value.selected
                .isEmpty(),
        )
    }

    @Test
    fun `toggle, select all, inverse and uninstalled`() {
        viewModel.onEvent(ClearDatabaseEvent.Toggle(1L))
        assertEquals(setOf(1L), viewModel.state.value.selected)

        viewModel.onEvent(ClearDatabaseEvent.SelectInverse)
        assertEquals(setOf(2L, 3L), viewModel.state.value.selected)

        viewModel.onEvent(ClearDatabaseEvent.SelectAll)
        assertEquals(setOf(1L, 2L, 3L), viewModel.state.value.selected)

        viewModel.onEvent(ClearDatabaseEvent.SelectUninstalled)
        assertEquals(setOf(3L), viewModel.state.value.selected)
        assertTrue(viewModel.state.value.hasUninstalled)

        viewModel.onEvent(ClearDatabaseEvent.Toggle(3L))
        assertTrue(
            viewModel.state.value.selected
                .isEmpty(),
        )
    }

    @Test
    fun `nothing selected asks nothing and cancel clears nothing`() {
        viewModel.onEvent(ClearDatabaseEvent.ClearRequested)
        assertFalse(viewModel.state.value.isConfirmVisible)

        viewModel.onEvent(ClearDatabaseEvent.Toggle(1L))
        viewModel.onEvent(ClearDatabaseEvent.ClearRequested)
        assertTrue(viewModel.state.value.isConfirmVisible)

        viewModel.onEvent(ClearDatabaseEvent.ClearDismissed)
        idle()

        assertFalse(viewModel.state.value.isConfirmVisible)
        assertTrue(fake.clears.isEmpty())
    }

    @Test
    fun `confirming clears the selection with the keep read choice and reloads`() {
        assertTrue(viewModel.state.value.isKeepingRead)

        viewModel.onEvent(ClearDatabaseEvent.Toggle(1L))
        viewModel.onEvent(ClearDatabaseEvent.Toggle(3L))
        viewModel.onEvent(ClearDatabaseEvent.ClearRequested)
        viewModel.onEvent(ClearDatabaseEvent.KeepReadChanged(isKeepingRead = false))
        viewModel.onEvent(ClearDatabaseEvent.ClearConfirmed)
        idle()

        assertEquals(listOf(setOf(1L, 3L) to false), fake.clears)
        assertEquals(listOf(2L), ids())
        assertTrue(
            viewModel.state.value.selected
                .isEmpty(),
        )
        assertTrue(viewModel.state.value.isCompleted)

        viewModel.onEvent(ClearDatabaseEvent.CompletedShown)
        assertFalse(viewModel.state.value.isCompleted)
    }

    @Test
    fun `an empty database shows the clean state`() {
        val empty = ClearDatabaseViewModel(FakeClearDatabaseSources(emptyList()))

        idle()

        assertFalse(empty.state.value.isLoading)
        assertTrue(
            empty.state.value.sources
                .isEmpty(),
        )
        assertFalse(empty.state.value.hasUninstalled)
    }

    private fun ids(): List<Long> =
        viewModel.state.value.sources
            .map { source -> source.id }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
    }
}
