package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MigrationUiStateTest {
    private val destination = WorkKey(sourceId = 2L, path = "/dest")
    private val candidate =
        MigrationCandidateRow(
            key = destination,
            title = "Obra",
            author = "Ana",
            chapterCount = 3,
        )
    private val plan =
        MigrationPlanSummary(
            destinationTitle = "Obra",
            chapters = 2,
            history = 1,
            categories = listOf("Lidos"),
            tracking = 1,
            downloads = 0,
            unmatchedChapters = 0,
            conflicts = listOf(MigrationConflictRow(kind = MigrationConflictKind.EXISTING_HISTORY, target = "/d1")),
        )
    private val result =
        MigrationApplySummary(
            destinationTitle = "Obra",
            writtenChapters = 2,
            writtenHistoryEntries = 1,
            linkedCategories = 1,
            writtenTracking = 1,
            downloadsReassociated = 0,
            downloadsFailed = 0,
        )

    @Test
    fun `loading finishes with source and ranked candidates`() {
        val state =
            MigrationUiState()
                .reduce(
                    MigrationEvent.Loaded(
                        sourceTitle = "Obra",
                        sourceKind = MediaKind.MANGA,
                        candidates = listOf(candidate),
                    ),
                )

        assertFalse(state.isLoading)
        assertEquals("Obra", state.sourceTitle)
        assertEquals(listOf(candidate), state.candidates)
    }

    @Test
    fun `missing source replaces the screen state`() {
        val state = MigrationUiState().reduce(MigrationEvent.Missing)

        assertFalse(state.isLoading)
        assertTrue(state.isMissing)
    }

    @Test
    fun `selecting a destination or mode requests a new plan`() {
        val loaded = MigrationUiState(isLoading = false)
        val selected = loaded.reduce(MigrationEvent.DestinationSelected(destination))
        val copied = selected.reduce(MigrationEvent.ModeSelected(MigrationMode.COPY))
        val noDestination = loaded.reduce(MigrationEvent.ModeSelected(MigrationMode.COPY))

        assertEquals(destination, selected.selectedDestination)
        assertTrue(selected.isPlanning)
        assertEquals(MigrationMode.COPY, copied.mode)
        assertTrue(copied.isPlanning)
        assertFalse(noDestination.isPlanning)
    }

    @Test
    fun `a built plan shows the summary and a rejection clears it`() {
        val planning = MigrationUiState(isLoading = false, isPlanning = true)
        val built = planning.reduce(MigrationEvent.PlanBuilt(plan))
        val rejected = built.reduce(MigrationEvent.PlanRejected(MigrationError.SAME_WORK))

        assertEquals(plan, built.plan)
        assertFalse(built.isPlanning)
        assertNull(rejected.plan)
        assertEquals(MigrationError.SAME_WORK, rejected.error)
    }

    @Test
    fun `applying shows busy state and returns the result or keeps the plan on failure`() {
        val ready = MigrationUiState(isLoading = false, plan = plan)
        val applying = ready.reduce(MigrationEvent.ApplyRequested)
        val applied = applying.reduce(MigrationEvent.Applied(result))
        val failed = applying.reduce(MigrationEvent.ApplyFailed(MigrationError.APPLY_FAILED))

        assertTrue(applying.isApplying)
        assertNull(applying.error)
        assertFalse(applied.isApplying)
        assertNull(applied.plan)
        assertEquals(result, applied.result)
        assertFalse(failed.isApplying)
        assertEquals(plan, failed.plan)
        assertEquals(MigrationError.APPLY_FAILED, failed.error)
    }

    @Test
    fun `online search state records loading results failures and retries`() {
        val loaded = MigrationUiState(isLoading = false)
        val searching = loaded.reduce(MigrationEvent.OnlineSearchRequested)
        val online = candidate.copy(sourceName = "MangaDex")
        val found = searching.reduce(MigrationEvent.OnlineLoaded(candidates = listOf(online), failedSources = 1))
        val failed = found.reduce(MigrationEvent.OnlineFailed)
        val retried = failed.reduce(MigrationEvent.OnlineSearchRequested)

        assertTrue(searching.isSearchingOnline)
        assertFalse(found.isSearchingOnline)
        assertEquals(listOf(online), found.onlineCandidates)
        assertEquals(1, found.onlineFailedSources)
        assertTrue(failed.hasOnlineSearchFailed)
        assertTrue(failed.onlineCandidates.isEmpty())
        assertFalse(retried.hasOnlineSearchFailed)
        assertTrue(retried.isSearchingOnline)
    }

    @Test
    fun `apply request without a plan is ignored`() {
        val state = MigrationUiState(isLoading = false)

        assertEquals(state, state.reduce(MigrationEvent.ApplyRequested))
    }

    @Test
    fun `start leaves the options step and clears an earlier pick`() {
        val picked = MigrationUiState(isLoading = false, isChoosingOptions = true, selectedDestination = destination)
        val started = picked.reduce(MigrationEvent.StartClicked)

        assertFalse(started.isChoosingOptions)
        assertTrue(started.isSearchingOnline)
        assertNull(started.selectedDestination)
    }
}
