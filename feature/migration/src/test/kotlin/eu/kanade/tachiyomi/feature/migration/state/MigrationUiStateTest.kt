package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MigrationUiStateTest {
    private val work = MigrationSide(key = WorkKey(sourceId = 1L, path = "/source"), title = "Obra")
    private val row = MigrationCandidateRow(key = WorkKey(sourceId = 2L, path = "/dest"), title = "Obra")
    private val other = MigrationCandidateRow(key = WorkKey(sourceId = 3L, path = "/other"), title = "Obra 2")
    private val loaded = MigrationUiState().reduce(MigrationEvent.Loaded(work = work, libraryRows = listOf(row)))
    private val planned =
        loaded
            .reduce(MigrationEvent.DestinationSelected(row.key))
            .reduce(MigrationEvent.PlanBuilt(plan = MigrationPlanSummary(), destination = null))

    @Test
    fun `a missing work says so`() {
        val state = MigrationUiState().reduce(MigrationEvent.Missing)

        assertTrue(state.isMissing)
        assertFalse(state.isLoading)
    }

    @Test
    fun `picking a destination goes back to the two works and drops the old plan`() {
        val state =
            planned
                .reduce(MigrationEvent.OnlineLoaded(rows = listOf(other)))
                .reduce(MigrationEvent.PageOpened(MigrationPage.DESTINATIONS))
                .reduce(MigrationEvent.DestinationSelected(other.key))

        assertEquals(MigrationPage.WORKS, state.page)
        assertEquals(other.key, state.destination?.key)
        assertTrue(state.isPlanning)
        assertNull(state.plan)
        assertFalse(state.isReady)
    }

    @Test
    fun `an unknown destination is ignored`() {
        assertEquals(loaded, loaded.reduce(MigrationEvent.DestinationSelected(other.key)))
    }

    @Test
    fun `the plan brings what the source said of the destination`() {
        val described = MigrationSide(key = row.key, title = "Obra", chapterCount = 52)
        val state = planned.reduce(MigrationEvent.PlanBuilt(plan = MigrationPlanSummary(), destination = described))

        assertEquals(described, state.destination)
        assertTrue(state.isReady)
    }

    @Test
    fun `the others leave out the picked work and count one work once`() {
        val state = planned.reduce(MigrationEvent.OnlineLoaded(rows = listOf(row, other)))

        assertEquals(1, state.otherCount)
    }

    @Test
    fun `nothing is asked before the plan is ready`() {
        assertNull(loaded.reduce(MigrationEvent.ConfirmRequested(MigrationMode.MOVE)).confirming)
        assertEquals(
            MigrationMode.COPY,
            planned.reduce(MigrationEvent.ConfirmRequested(MigrationMode.COPY)).confirming,
        )
    }

    @Test
    fun `only a confirmed migration is applied`() {
        assertFalse(planned.reduce(MigrationEvent.ApplyRequested).isApplying)

        val state =
            planned
                .reduce(MigrationEvent.ConfirmRequested(MigrationMode.MOVE))
                .reduce(MigrationEvent.ApplyRequested)

        assertTrue(state.isApplying)
        assertNull(state.confirming)
        assertFalse(state.isReady)
        assertEquals(state, state.reduce(MigrationEvent.PageOpened(MigrationPage.DESTINATIONS)))
    }

    @Test
    fun `a failure keeps the plan to try again`() {
        val state = planned.reduce(MigrationEvent.ApplyFailed(MigrationError.APPLY_FAILED))

        assertEquals(MigrationError.APPLY_FAILED, state.error)
        assertTrue(state.isReady)
    }

    @Test
    fun `a new box asks for the plan again`() {
        val state = planned.reduce(MigrationEvent.Options(MigrationOptionsEvent.FlagToggled(MigrationFlag.HISTORY)))

        assertTrue(state.isPlanning)
        assertFalse(state.isReady)
        assertFalse(state.options.values.flags.hasHistory)
    }
}
