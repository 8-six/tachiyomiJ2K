package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.data.migration.MigrationApplyReport
import eu.kanade.tachiyomi.core.data.migration.MigrationAutoMatch
import eu.kanade.tachiyomi.core.data.migration.MigrationCandidates
import eu.kanade.tachiyomi.core.data.migration.MigrationDestinationPrepareOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationDownloadRelocation
import eu.kanade.tachiyomi.core.data.migration.MigrationOnlineCandidates
import eu.kanade.tachiyomi.core.data.migration.MigrationPlanOutcome
import eu.kanade.tachiyomi.core.data.migration.ScoredMigrationOnlineCandidate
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
    private val destinationKey = WorkKey(sourceId = 2L, path = "/dest")
    private val plan = samplePlan(mode = MigrationMode.MOVE)

    @Test
    fun `loading lists ranked candidates from the store`() =
        runTest(main.testDispatcher) {
            val store =
                FakeMigrationStore(
                    candidatesResult = candidates(),
                    planOutcome = MigrationPlanOutcome.Planned(plan),
                )
            val viewModel = viewModel(store)

            advanceUntilIdle()

            assertEquals("Obra", viewModel.state.value.sourceTitle)
            assertEquals(MediaKind.MANGA, viewModel.state.value.sourceKind)
            assertEquals(
                listOf(destinationKey),
                viewModel.state.value.candidates
                    .map { it.key },
            )
            assertFalse(viewModel.state.value.isLoading)
        }

    @Test
    fun `selecting a destination builds a plan and changing mode rebuilds it`() =
        runTest(main.testDispatcher) {
            val store =
                FakeMigrationStore(
                    candidatesResult = candidates(),
                    planOutcome = MigrationPlanOutcome.Planned(plan),
                )
            val viewModel = viewModel(store)

            advanceUntilIdle()

            viewModel.onEvent(MigrationEvent.DestinationSelected(destinationKey))
            advanceUntilIdle()
            viewModel.onEvent(MigrationEvent.ModeSelected(MigrationMode.COPY))
            advanceUntilIdle()

            assertEquals(
                listOf(
                    PlanRequest(
                        source = sourceKey,
                        destination = destinationKey,
                        mode = MigrationMode.MOVE,
                        now = 900L,
                    ),
                    PlanRequest(
                        source = sourceKey,
                        destination = destinationKey,
                        mode = MigrationMode.COPY,
                        now = 900L,
                    ),
                ),
                store.requests,
            )
            assertEquals(
                "Obra",
                viewModel.state.value.plan
                    ?.destinationTitle,
            )
            assertNotNull(viewModel.state.value.plan)
        }

    @Test
    fun `confirming applies the current plan and exposes the result`() =
        runTest(main.testDispatcher) {
            val store =
                FakeMigrationStore(
                    candidatesResult = candidates(),
                    planOutcome = MigrationPlanOutcome.Planned(plan),
                    applyResult =
                        Result.success(
                            MigrationApplyReport(
                                destination = destinationKey,
                                writtenChapters = 2,
                                writtenHistoryEntries = 1,
                                linkedCategories = 1,
                                writtenTracking = 0,
                                downloads = emptyList(),
                                downloadRelocation =
                                    MigrationDownloadRelocation(
                                        reassociated = 2,
                                        existing = 1,
                                        missing = 0,
                                        failed = 1,
                                    ),
                            ),
                        ),
                )
            val viewModel = viewModel(store)

            advanceUntilIdle()
            viewModel.onEvent(MigrationEvent.DestinationSelected(destinationKey))
            advanceUntilIdle()

            viewModel.onEvent(MigrationEvent.ApplyRequested)
            advanceUntilIdle()

            assertEquals(plan, store.applied)
            assertEquals(
                MigrationApplySummary(
                    destinationTitle = "Obra",
                    writtenChapters = 2,
                    writtenHistoryEntries = 1,
                    linkedCategories = 1,
                    writtenTracking = 0,
                    downloadsReassociated = 3,
                    downloadsFailed = 1,
                ),
                viewModel.state.value.result,
            )
            assertFalse(viewModel.state.value.isApplying)
            assertNull(viewModel.state.value.plan)
        }

    @Test
    fun `a missing source marks the state missing`() =
        runTest(main.testDispatcher) {
            val store = FakeMigrationStore(candidatesResult = null)
            val viewModel = viewModel(store)

            advanceUntilIdle()

            assertTrue(viewModel.state.value.isMissing)
            assertFalse(viewModel.state.value.isLoading)
        }

    @Test
    fun `a rejected plan shows an error and a failed apply keeps the plan`() =
        runTest(main.testDispatcher) {
            val store =
                FakeMigrationStore(
                    candidatesResult = candidates(),
                    planOutcome = MigrationPlanOutcome.Rejected(MigrationPlanningResult.Rejection.SameWork(sourceKey)),
                )
            val viewModel = viewModel(store)

            advanceUntilIdle()

            viewModel.onEvent(MigrationEvent.DestinationSelected(destinationKey))
            advanceUntilIdle()

            assertEquals(MigrationError.SAME_WORK, viewModel.state.value.error)
            assertNull(viewModel.state.value.plan)

            store.planOutcome = MigrationPlanOutcome.Planned(plan)
            store.applyResult = Result.failure(IllegalStateException("disk"))
            viewModel.onEvent(MigrationEvent.ModeSelected(MigrationMode.COPY))
            advanceUntilIdle()
            viewModel.onEvent(MigrationEvent.ApplyRequested)
            advanceUntilIdle()

            assertEquals(MigrationError.APPLY_FAILED, viewModel.state.value.error)
            assertNotNull(viewModel.state.value.plan)
            assertNull(viewModel.state.value.result)
        }

    @Test
    fun `selecting an online candidate prepares it before building the plan`() =
        runTest(main.testDispatcher) {
            val online = onlineCandidate()
            val store =
                FakeMigrationStore(
                    candidatesResult = candidates(),
                    planOutcome = MigrationPlanOutcome.Planned(plan),
                    onlineResult =
                        MigrationOnlineCandidates(
                            sourceTitle = "Obra",
                            sourceKind = MediaKind.MANGA,
                            candidates = listOf(ScoredMigrationOnlineCandidate(candidate = online, score = 0.9)),
                            failedSources = 1,
                        ),
                )
            val viewModel = viewModel(store)

            advanceUntilIdle()
            viewModel.onEvent(MigrationEvent.QuerySubmitted)
            advanceUntilIdle()

            assertEquals(
                listOf("OnlineSource"),
                viewModel.state.value.onlineCandidates
                    .map { row -> row.sourceName },
            )
            assertEquals(1, viewModel.state.value.onlineFailedSources)
            assertFalse(viewModel.state.value.isSearchingOnline)

            viewModel.onEvent(MigrationEvent.DestinationSelected(destinationKey))
            advanceUntilIdle()

            assertEquals(listOf(online), store.prepared)
            assertEquals(
                listOf(
                    PlanRequest(
                        source = sourceKey,
                        destination = destinationKey,
                        mode = MigrationMode.MOVE,
                        now = 900L,
                    ),
                ),
                store.requests,
            )
            assertNotNull(viewModel.state.value.plan)
        }

    @Test
    fun `a failed online destination fetch shows an error and does not build a plan`() =
        runTest(main.testDispatcher) {
            val online = onlineCandidate()
            val store =
                FakeMigrationStore(
                    candidatesResult = candidates(),
                    onlineResult =
                        MigrationOnlineCandidates(
                            sourceTitle = "Obra",
                            sourceKind = MediaKind.MANGA,
                            candidates = listOf(ScoredMigrationOnlineCandidate(candidate = online, score = 0.9)),
                            failedSources = 0,
                        ),
                    prepareOutcome = MigrationDestinationPrepareOutcome.Failed,
                )
            val viewModel = viewModel(store)

            advanceUntilIdle()
            viewModel.onEvent(MigrationEvent.QuerySubmitted)
            advanceUntilIdle()
            viewModel.onEvent(MigrationEvent.DestinationSelected(destinationKey))
            advanceUntilIdle()

            assertEquals(listOf(online), store.prepared)
            assertEquals(emptyList<PlanRequest>(), store.requests)
            assertEquals(MigrationError.DESTINATION_FETCH_FAILED, viewModel.state.value.error)
            assertNull(viewModel.state.value.plan)
            assertFalse(viewModel.state.value.isPlanning)
        }

    @Test
    fun `an online search failure can be retried`() =
        runTest(main.testDispatcher) {
            val store =
                FakeMigrationStore(
                    candidatesResult = candidates(),
                    onlineResult = null,
                )
            val viewModel = viewModel(store)

            advanceUntilIdle()

            assertTrue(viewModel.state.value.hasOnlineSearchFailed)
            assertFalse(viewModel.state.value.isSearchingOnline)

            store.onlineResult =
                MigrationOnlineCandidates(
                    sourceTitle = "Obra",
                    sourceKind = MediaKind.MANGA,
                    candidates = emptyList(),
                    failedSources = 0,
                )
            viewModel.onEvent(MigrationEvent.OnlineSearchRequested)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.hasOnlineSearchFailed)
            assertTrue(
                viewModel.state.value.onlineCandidates
                    .isEmpty(),
            )
        }

    @Test
    fun `the pre-migration step waits for start and the match is picked with its plan`() =
        runTest(main.testDispatcher) {
            val store = matchingStore()
            val viewModel = viewModel(store = store, isSkipping = false)

            advanceUntilIdle()

            assertTrue(viewModel.state.value.isChoosingOptions)
            assertEquals(emptyList<WorkKey>(), store.matchRequests)

            viewModel.onEvent(MigrationEvent.StartClicked)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isChoosingOptions)
            assertEquals(listOf(sourceKey), store.matchRequests)
            assertEquals(destinationKey, viewModel.state.value.selectedDestination)
            assertNotNull(viewModel.state.value.plan)
            // The match already read the destination.
            assertEquals(emptyList<MigrationOnlineCandidate>(), store.prepared)
        }

    @Test
    fun `a skipped pre-migration step searches at once and can be opened again`() =
        runTest(main.testDispatcher) {
            val store = matchingStore()
            val viewModel = viewModel(store)

            advanceUntilIdle()

            assertEquals(listOf(sourceKey), store.matchRequests)
            assertFalse(viewModel.state.value.isChoosingOptions)

            viewModel.onEvent(MigrationEvent.OptionsRequested)

            assertTrue(viewModel.state.value.isChoosingOptions)
        }

    @Test
    fun `a manual search asks the picked sources with the typed text`() =
        runTest(main.testDispatcher) {
            val store = FakeMigrationStore(candidatesResult = candidates())

            store.sourceOptions += MigrationSourceOption(id = 7L, name = "MangaDex", language = "en")
            val viewModel = viewModel(store)

            advanceUntilIdle()
            viewModel.onEvent(MigrationEvent.QueryChanged("Obra nova"))
            viewModel.onEvent(MigrationEvent.QuerySubmitted)
            advanceUntilIdle()

            assertEquals("Obra nova", store.searches.single().query)
            assertEquals(listOf(7L), store.searches.single().sourceIds)
        }

    private fun viewModel(
        store: FakeMigrationStore,
        isSkipping: Boolean = true,
    ): MigrationViewModel =
        MigrationViewModel(
            source = sourceKey,
            store = store,
            clock = { 900L },
            settings = InMemoryMigrationSettings(MigrationSettingsValues(isPreMigrationSkipped = isSkipping)),
        )

    private fun matchingStore(): FakeMigrationStore =
        FakeMigrationStore(
            candidatesResult = candidates(),
            planOutcome = MigrationPlanOutcome.Planned(plan),
        ).apply {
            matches[sourceKey] =
                MigrationAutoMatch.Found(
                    destination = onlineCandidate(),
                    chapterCount = 3,
                    alternatives = listOf(onlineCandidate()),
                    failedSources = 0,
                )
        }

    private fun onlineCandidate(): MigrationOnlineCandidate =
        MigrationOnlineCandidate(
            key = destinationKey,
            sourceName = "OnlineSource",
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
                                key = destinationKey,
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
