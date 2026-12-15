package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.data.migration.MigrationApplyReport
import eu.kanade.tachiyomi.core.data.migration.MigrationCandidates
import eu.kanade.tachiyomi.core.data.migration.MigrationDestinationPrepareOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationDownloadRelocation
import eu.kanade.tachiyomi.core.data.migration.MigrationOnlineCandidates
import eu.kanade.tachiyomi.core.data.migration.MigrationPlanOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationStore
import eu.kanade.tachiyomi.core.data.migration.ScoredMigrationOnlineCandidate
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.migration.MigrationCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationChapterWrite
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import eu.kanade.tachiyomi.domain.migration.MigrationPlanningResult
import eu.kanade.tachiyomi.domain.migration.MigrationReadHistory
import eu.kanade.tachiyomi.domain.migration.MigrationUnmatched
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
            val viewModel = MigrationViewModel(source = sourceKey, store = store, clock = { 900L })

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
            val viewModel = MigrationViewModel(source = sourceKey, store = store, clock = { 900L })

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
            val viewModel = MigrationViewModel(source = sourceKey, store = store, clock = { 900L })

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
            val viewModel = MigrationViewModel(source = sourceKey, store = store, clock = { 900L })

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
            val viewModel = MigrationViewModel(source = sourceKey, store = store, clock = { 900L })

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
            val viewModel = MigrationViewModel(source = sourceKey, store = store, clock = { 900L })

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
            val viewModel = MigrationViewModel(source = sourceKey, store = store, clock = { 900L })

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
            val viewModel = MigrationViewModel(source = sourceKey, store = store, clock = { 900L })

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

    private data class PlanRequest(
        val source: WorkKey,
        val destination: WorkKey,
        val mode: MigrationMode,
        val now: Long,
    )

    private class FakeMigrationStore(
        var candidatesResult: MigrationCandidates?,
        var planOutcome: MigrationPlanOutcome = MigrationPlanOutcome.Missing,
        var applyResult: Result<MigrationApplyReport> = Result.failure(IllegalStateException("not set")),
        var onlineResult: MigrationOnlineCandidates? =
            MigrationOnlineCandidates(
                sourceTitle = "Obra",
                sourceKind = MediaKind.MANGA,
                candidates = emptyList(),
                failedSources = 0,
            ),
        var prepareOutcome: MigrationDestinationPrepareOutcome = MigrationDestinationPrepareOutcome.Ready,
    ) : MigrationStore {
        val requests = mutableListOf<PlanRequest>()
        val prepared = mutableListOf<MigrationOnlineCandidate>()
        var applied: MigrationPlan? = null

        override suspend fun candidates(source: WorkKey): MigrationCandidates? = candidatesResult

        override suspend fun onlineCandidates(source: WorkKey): MigrationOnlineCandidates? = onlineResult

        override suspend fun prepareOnlineDestination(
            candidate: MigrationOnlineCandidate,
        ): MigrationDestinationPrepareOutcome {
            prepared += candidate

            return prepareOutcome
        }

        override suspend fun plan(
            source: WorkKey,
            destination: WorkKey,
            mode: MigrationMode,
            now: Long,
        ): MigrationPlanOutcome {
            requests += PlanRequest(source = source, destination = destination, mode = mode, now = now)

            return planOutcome
        }

        override suspend fun apply(plan: MigrationPlan): Result<MigrationApplyReport> {
            applied = plan

            return applyResult
        }
    }

    private companion object {
        fun samplePlan(mode: MigrationMode): MigrationPlan =
            MigrationPlan(
                source = Work(key = WorkKey(1L, "/source"), title = "Obra", kind = MediaKind.MANGA, isFavorite = true),
                destination =
                    Work(
                        key = WorkKey(2L, "/dest"),
                        title = "Obra",
                        kind = MediaKind.MANGA,
                        isFavorite = true,
                    ),
                destinationAuthor = "Ana",
                destinationDateAdded = 900L,
                mode = mode,
                chapters =
                    listOf(
                        MigrationChapterWrite(
                            path = "/d1",
                            title = "Chapter 1",
                            sourceOrder = 1L,
                            position = ReadingPosition.Page(5L),
                            isRead = true,
                            isBookmarked = false,
                            sourcePaths = listOf("/s1"),
                        ),
                    ),
                history = listOf(MigrationReadHistory(chapterPath = "/d1", lastRead = 300L, readDuration = 60L)),
                categories = listOf("Lidos"),
                tracking = emptyList(),
                downloads = emptyList(),
                unmatched = MigrationUnmatched(emptyList(), emptyList(), emptyList()),
                conflicts = emptyList(),
            )
    }
}
