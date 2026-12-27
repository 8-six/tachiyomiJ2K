package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.data.migration.MigrationApplyReport
import eu.kanade.tachiyomi.core.data.migration.MigrationAutoMatch
import eu.kanade.tachiyomi.core.data.migration.MigrationCandidates
import eu.kanade.tachiyomi.core.data.migration.MigrationDestinationPrepareOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationPlanOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationWorkSummary
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.migration.MigrationCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationPlanningResult
import eu.kanade.tachiyomi.domain.migration.MigrationSourceOption
import eu.kanade.tachiyomi.domain.migration.ScoredMigrationCandidate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class MigrationViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val sourceKey = WorkKey(sourceId = 1L, path = "/source")
    private val libraryKey = WorkKey(sourceId = 2L, path = "/dest")
    private val onlineKey = WorkKey(sourceId = 7L, path = "/online")
    private val plan = samplePlan(mode = MigrationMode.MOVE)
    private val receipts = MigrationReceipts()

    @Test
    fun `the best match is searched for at once and planned as a move`() =
        runTest(main.testDispatcher) {
            val store = store()
            val viewModel = viewModel(store)

            advanceUntilIdle()

            val state = viewModel.state.value

            assertEquals(listOf(sourceKey), store.matchRequests)
            assertEquals("Obra", state.work?.title)
            assertEquals(listOf(libraryKey), state.libraryRows.map { row -> row.key })
            assertEquals(onlineKey, state.destination?.key)
            assertEquals(MigrationMode.MOVE, store.requests.single().mode)
            assertTrue(state.isReady)
            assertFalse(state.isSearching)
            // The match already read the destination.
            assertEquals(emptyList<MigrationOnlineCandidate>(), store.prepared)
        }

    @Test
    fun `the plan fills in the destination's side`() =
        runTest(main.testDispatcher) {
            val viewModel = viewModel(store())

            advanceUntilIdle()

            val destination = viewModel.state.value.destination

            assertEquals(52, destination?.chapterCount)
            assertEquals(1, destination?.readCount)
        }

    @Test
    fun `without a match the library is still there to pick from`() =
        runTest(main.testDispatcher) {
            val store = store().apply { matches[sourceKey] = MigrationAutoMatch.NotFound(emptyList(), 1) }
            val viewModel = viewModel(store)

            advanceUntilIdle()

            assertNull(viewModel.state.value.destination)
            assertEquals(1, viewModel.state.value.failedSources)

            viewModel.onEvent(MigrationEvent.DestinationSelected(libraryKey))
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isReady)
            assertEquals(emptyList<MigrationOnlineCandidate>(), store.prepared)
        }

    @Test
    fun `a match that comes late leaves the user's pick alone`() =
        runTest(main.testDispatcher) {
            val viewModel = viewModel(store())

            advanceUntilIdle()
            viewModel.onEvent(MigrationEvent.StartClicked)
            viewModel.onEvent(MigrationEvent.DestinationSelected(libraryKey))
            advanceUntilIdle()

            assertEquals(
                libraryKey,
                viewModel.state.value.destination
                    ?.key,
            )
        }

    @Test
    fun `a missing work marks the state missing`() =
        runTest(main.testDispatcher) {
            val viewModel = viewModel(FakeMigrationStore(candidatesResult = null))

            advanceUntilIdle()

            assertTrue(viewModel.state.value.isMissing)
        }

    @Test
    fun `an online result is read before its plan, and a failed read can be retried`() =
        runTest(main.testDispatcher) {
            val store =
                store().apply {
                    matches[sourceKey] = MigrationAutoMatch.NotFound(listOf(onlineCandidate()), 0)
                    prepareOutcome = MigrationDestinationPrepareOutcome.Failed
                }

            val viewModel = viewModel(store)

            advanceUntilIdle()
            viewModel.onEvent(MigrationEvent.DestinationSelected(onlineKey))
            advanceUntilIdle()

            assertEquals(MigrationError.DESTINATION_FETCH_FAILED, viewModel.state.value.error)
            assertEquals(emptyList<PlanRequest>(), store.requests)

            store.prepareOutcome = MigrationDestinationPrepareOutcome.Ready
            viewModel.onEvent(MigrationEvent.PlanRetried)
            advanceUntilIdle()

            assertNull(viewModel.state.value.error)
            assertTrue(viewModel.state.value.isReady)
        }

    @Test
    fun `a rejected plan says why`() =
        runTest(main.testDispatcher) {
            val store =
                store().apply {
                    planOutcome =
                        MigrationPlanOutcome.Rejected(MigrationPlanningResult.Rejection.SameWork(sourceKey))
                }

            val viewModel = viewModel(store)

            advanceUntilIdle()

            assertEquals(MigrationError.SAME_WORK, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isReady)
        }

    @Test
    fun `a manual search asks the picked sources with the typed text`() =
        runTest(main.testDispatcher) {
            val store = store()
            val viewModel = viewModel(store)

            advanceUntilIdle()
            viewModel.onEvent(MigrationEvent.QueryChanged("Obra nova"))
            viewModel.onEvent(MigrationEvent.QuerySubmitted)
            advanceUntilIdle()

            assertEquals("Obra nova", store.searches.single().query)
            assertEquals(listOf(7L), store.searches.single().sourceIds)
        }

    @Test
    fun `a failed manual search can be asked again`() =
        runTest(main.testDispatcher) {
            val store = store().apply { onlineResult = null }
            val viewModel = viewModel(store)

            advanceUntilIdle()
            viewModel.onEvent(MigrationEvent.QuerySubmitted)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.hasSearchFailed)
            assertFalse(viewModel.state.value.isSearching)
        }

    @Test
    fun `a copy is planned again as a copy and leaves its receipt`() =
        runTest(main.testDispatcher) {
            val store = store().apply { applyResult = Result.success(report()) }
            val viewModel = viewModel(store)

            advanceUntilIdle()
            viewModel.onEvent(MigrationEvent.ConfirmRequested(MigrationMode.COPY))
            viewModel.onEvent(MigrationEvent.ApplyRequested)
            advanceUntilIdle()

            val receipt = viewModel.state.value.receipt

            assertEquals(MigrationMode.COPY, store.requests.last().mode)
            assertNotNull(receipt)
            assertEquals(receipt, receipts.unreadOf(onlineKey))
            assertFalse(viewModel.state.value.isApplying)
        }

    @Test
    fun `a failed write keeps the sheet and can be tried again`() =
        runTest(main.testDispatcher) {
            val viewModel = viewModel(store())

            advanceUntilIdle()
            viewModel.onEvent(MigrationEvent.ConfirmRequested(MigrationMode.MOVE))
            viewModel.onEvent(MigrationEvent.ApplyRequested)
            advanceUntilIdle()

            assertEquals(MigrationError.APPLY_FAILED, viewModel.state.value.error)
            assertTrue(viewModel.state.value.isReady)
            assertNull(viewModel.state.value.receipt)
        }

    private fun viewModel(store: FakeMigrationStore): MigrationViewModel =
        MigrationViewModel(source = sourceKey, store = store, clock = { 900L }, receipts = receipts)

    private fun store(): FakeMigrationStore =
        FakeMigrationStore(
            candidatesResult = candidates(),
            planOutcome = MigrationPlanOutcome.Planned(plan),
        ).apply {
            sourceOptions += MigrationSourceOption(id = 7L, name = "MangaPlus", language = "en")
            summaries[sourceKey] = summary(key = sourceKey, chapterCount = 48)
            summaries[onlineKey] = summary(key = onlineKey, chapterCount = 52)
            matches[sourceKey] =
                MigrationAutoMatch.Found(
                    destination = onlineCandidate(),
                    chapterCount = 52,
                    alternatives = listOf(onlineCandidate()),
                    failedSources = 0,
                )
        }

    private fun summary(
        key: WorkKey,
        chapterCount: Int,
    ): MigrationWorkSummary =
        MigrationWorkSummary(
            key = key,
            title = "Obra",
            author = "Ana",
            kind = MediaKind.MANGA,
            chapterCount = chapterCount,
            sourceName = "Fonte",
        )

    private fun report(): MigrationApplyReport =
        MigrationApplyReport(
            destination = onlineKey,
            writtenChapters = 2,
            writtenHistoryEntries = 1,
            linkedCategories = 1,
            writtenTracking = 0,
            downloads = emptyList(),
        )

    private fun onlineCandidate(): MigrationOnlineCandidate =
        MigrationOnlineCandidate(
            key = onlineKey,
            sourceName = "MangaPlus",
            title = "Obra",
            author = "Ana",
            kind = MediaKind.MANGA,
        )

    private fun candidates(): MigrationCandidates =
        MigrationCandidates(
            sourceTitle = "Obra",
            sourceKind = MediaKind.MANGA,
            candidates =
                listOf(
                    ScoredMigrationCandidate(
                        candidate =
                            MigrationCandidate(
                                key = libraryKey,
                                title = "Obra",
                                author = "Ana",
                                kind = MediaKind.MANGA,
                                chapterCount = 2,
                            ),
                        score = 0.95,
                    ),
                ),
        )
}
