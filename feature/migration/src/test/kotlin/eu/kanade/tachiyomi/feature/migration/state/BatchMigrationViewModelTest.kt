package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.data.migration.MigrationApplyReport
import eu.kanade.tachiyomi.core.data.migration.MigrationAutoMatch
import eu.kanade.tachiyomi.core.data.migration.MigrationDownloadRelocation
import eu.kanade.tachiyomi.core.data.migration.MigrationPlanOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationWorkSummary
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class BatchMigrationViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val frieren = WorkKey(sourceId = 1L, path = "/frieren")
    private val dandadan = WorkKey(sourceId = 1L, path = "/dandadan")
    private val frierenDestination = WorkKey(sourceId = 2L, path = "/frieren")

    @Test
    fun `loading lists every work and waits on the pre-migration options`() =
        runTest(main.testDispatcher) {
            val viewModel = viewModel(store = store())

            advanceUntilIdle()

            val state = viewModel.state.value

            assertEquals(BatchMigrationPhase.OPTIONS, state.phase)
            assertEquals(listOf("Frieren", "Dandadan"), state.items.map { item -> item.title })
            assertEquals(listOf(BatchMigrationStatus.WAITING, BatchMigrationStatus.WAITING), state.statuses())
        }

    @Test
    fun `start searches each work in turn and marks what it found`() =
        runTest(main.testDispatcher) {
            val store = store()
            val viewModel = viewModel(store = store)

            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.StartClicked)
            advanceUntilIdle()

            assertEquals(listOf(frieren, dandadan), store.matchRequests)
            assertEquals(
                listOf(BatchMigrationStatus.FOUND, BatchMigrationStatus.NOT_FOUND),
                viewModel.state.value.statuses(),
            )
            assertEquals(1, viewModel.state.value.foundCount)
        }

    @Test
    fun `skipping pre-migration starts the search at once`() =
        runTest(main.testDispatcher) {
            val settings = InMemoryMigrationSettings(MigrationSettingsValues(isPreMigrationSkipped = true))
            val store = store()

            BatchMigrationViewModel(sources = listOf(frieren, dandadan), store = store, settings = settings)
            advanceUntilIdle()

            assertEquals(listOf(frieren, dandadan), store.matchRequests)
        }

    @Test
    fun `unchecked boxes are saved and reach every plan`() =
        runTest(main.testDispatcher) {
            val settings = InMemoryMigrationSettings()
            val store = store()
            val viewModel = viewModel(store = store, settings = settings)

            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.Options(MigrationOptionsEvent.FlagToggled(MigrationFlag.TRACKING)))
            viewModel.onEvent(BatchMigrationEvent.StartClicked)
            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.ApplyAllClicked(MigrationMode.MOVE))
            viewModel.onEvent(BatchMigrationEvent.ApplyConfirmed)
            advanceUntilIdle()

            assertFalse(settings.read().flags.hasTracking)
            assertEquals(listOf(false), store.requests.map { request -> request.flags.hasTracking })
        }

    @Test
    fun `apply asks first, then migrates the found works and reports the rest`() =
        runTest(main.testDispatcher) {
            val store = store()
            val viewModel = viewModel(store = store)

            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.StartClicked)
            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.ApplyAllClicked(MigrationMode.COPY))
            advanceUntilIdle()

            assertEquals(MigrationMode.COPY, viewModel.state.value.confirmingMode)
            assertEquals(emptyList<Any>(), store.appliedPlans)

            viewModel.onEvent(BatchMigrationEvent.ApplyConfirmed)
            advanceUntilIdle()

            val report = checkNotNull(viewModel.state.value.report)

            assertEquals(BatchMigrationPhase.REPORT, viewModel.state.value.phase)
            assertEquals(1, store.appliedPlans.size)
            assertEquals(MigrationMode.COPY, store.requests.single().mode)
            assertEquals(1, report.migrated)
            assertEquals(1, report.skipped)
            assertEquals(2, report.totals.downloadsReassociated)
            assertEquals(
                listOf(BatchMigrationOutcomeKind.COPIED, BatchMigrationOutcomeKind.NOT_FOUND),
                report.rows.map { row -> row.outcome },
            )
        }

    @Test
    fun `dismissing the confirmation applies nothing`() =
        runTest(main.testDispatcher) {
            val store = store()
            val viewModel = viewModel(store = store)

            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.StartClicked)
            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.ApplyAllClicked(MigrationMode.MOVE))
            viewModel.onEvent(BatchMigrationEvent.ConfirmDismissed)
            advanceUntilIdle()

            assertNull(viewModel.state.value.confirmingMode)
            assertEquals(BatchMigrationPhase.REVIEW, viewModel.state.value.phase)
            assertEquals(emptyList<Any>(), store.appliedPlans)
        }

    @Test
    fun `a skipped work is reported, not migrated`() =
        runTest(main.testDispatcher) {
            val store = store()
            val viewModel = viewModel(store = store)

            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.StartClicked)
            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.SkipClicked(frieren))

            assertFalse(viewModel.state.value.isApplyAvailable)
            assertEquals(emptyList<Any>(), store.appliedPlans)
        }

    @Test
    fun `a failing work fails alone`() =
        runTest(main.testDispatcher) {
            val store = store().apply { applyResult = Result.failure(IllegalStateException("disk")) }
            val viewModel = viewModel(store = store)

            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.StartClicked)
            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.ApplyAllClicked(MigrationMode.MOVE))
            viewModel.onEvent(BatchMigrationEvent.ApplyConfirmed)
            advanceUntilIdle()

            val report = checkNotNull(viewModel.state.value.report)

            assertEquals(0, report.migrated)
            assertEquals(1, report.failed)
            assertEquals(1, report.skipped)
        }

    @Test
    fun `migrate now moves one row and leaves the rest in the list`() =
        runTest(main.testDispatcher) {
            val store = store()
            val viewModel = viewModel(store = store)

            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.StartClicked)
            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.MigrateNowClicked(key = frieren, mode = MigrationMode.MOVE))
            advanceUntilIdle()

            assertEquals(
                listOf(dandadan),
                viewModel.state.value.items
                    .map { item -> item.key },
            )
            assertEquals(listOf(frieren), store.requests.map { request -> request.source })
        }

    @Test
    fun `a work is migrated once however often it is asked for`() =
        runTest(main.testDispatcher) {
            val store = store()
            val viewModel = viewModel(store = store)

            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.StartClicked)
            advanceUntilIdle()
            repeat(2) {
                viewModel.onEvent(BatchMigrationEvent.MigrateNowClicked(key = frieren, mode = MigrationMode.MOVE))
            }

            viewModel.onEvent(BatchMigrationEvent.ApplyAllClicked(MigrationMode.MOVE))
            viewModel.onEvent(BatchMigrationEvent.ApplyConfirmed)
            advanceUntilIdle()

            assertEquals(listOf(frieren), store.requests.map { request -> request.source })
            assertEquals(
                1,
                viewModel.state.value.report
                    ?.migrated,
            )
        }

    @Test
    fun `a work left out while it waits is not searched`() =
        runTest(main.testDispatcher) {
            val store = store()
            val viewModel = viewModel(store)

            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.StartClicked)
            viewModel.onEvent(BatchMigrationEvent.SkipClicked(dandadan))
            advanceUntilIdle()

            assertFalse(dandadan in store.matchRequests)
            assertEquals(
                BatchMigrationStatus.SKIPPED,
                viewModel.state.value
                    .statuses()
                    .last(),
            )
        }

    @Test
    fun `opening the options again and starting searches every work but the ones left out`() =
        runTest(main.testDispatcher) {
            val store = store()
            val viewModel = viewModel(store)

            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.StartClicked)
            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.SkipClicked(dandadan))
            viewModel.onEvent(BatchMigrationEvent.OptionsRequested)

            assertEquals(BatchMigrationPhase.OPTIONS, viewModel.state.value.phase)

            viewModel.onEvent(BatchMigrationEvent.StartClicked)
            advanceUntilIdle()

            assertEquals(2, store.matchRequests.count { key -> key == frieren })
            assertEquals(1, store.matchRequests.count { key -> key == dandadan })
        }

    @Test
    fun `closing the options returns to the list as it was`() =
        runTest(main.testDispatcher) {
            val viewModel = viewModel(store())

            advanceUntilIdle()
            viewModel.onEvent(BatchMigrationEvent.StartClicked)
            advanceUntilIdle()

            val before = viewModel.state.value

            viewModel.onEvent(BatchMigrationEvent.OptionsRequested)
            viewModel.onEvent(BatchMigrationEvent.OptionsClosed)

            assertEquals(before, viewModel.state.value)
        }

    private fun viewModel(
        store: FakeMigrationStore,
        settings: MigrationSettings = InMemoryMigrationSettings(),
    ): BatchMigrationViewModel =
        BatchMigrationViewModel(
            sources = listOf(frieren, dandadan),
            store = store,
            settings = settings,
            clock = { 900L },
        )

    private fun store(): FakeMigrationStore =
        FakeMigrationStore(
            applyResult =
                Result.success(
                    MigrationApplyReport(
                        destination = frierenDestination,
                        writtenChapters = 1,
                        writtenHistoryEntries = 1,
                        linkedCategories = 1,
                        writtenTracking = 0,
                        downloads = emptyList(),
                        downloadRelocation = MigrationDownloadRelocation(reassociated = 2),
                    ),
                ),
        ).apply {
            summaries[frieren] = summary(frieren, "Frieren")
            summaries[dandadan] = summary(dandadan, "Dandadan")
            matches[frieren] =
                MigrationAutoMatch.Found(
                    destination =
                        MigrationOnlineCandidate(
                            key = frierenDestination,
                            sourceName = "MangaDex",
                            title = "Frieren",
                            author = null,
                            kind = MediaKind.MANGA,
                        ),
                    chapterCount = 3,
                    alternatives = emptyList(),
                    failedSources = 0,
                )
            matches[dandadan] = MigrationAutoMatch.NotFound(alternatives = emptyList(), failedSources = 0)
            plans[frieren] =
                MigrationPlanOutcome.Planned(
                    samplePlan(mode = MigrationMode.MOVE, source = frieren, destination = frierenDestination),
                )
        }

    private fun summary(
        key: WorkKey,
        title: String,
    ): MigrationWorkSummary =
        MigrationWorkSummary(
            key = key,
            title = title,
            author = null,
            kind = MediaKind.MANGA,
            chapterCount = 3,
            sourceName = "Old source",
        )

    private fun BatchMigrationUiState.statuses(): List<BatchMigrationStatus> = items.map { item -> item.status }
}
