package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.state.BatchManualSearch
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationItem
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationOutcomeKind
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationPhase
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationReportRow
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationReportSummary
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationStatus
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationUiState
import eu.kanade.tachiyomi.feature.migration.state.MigrationApplySummary
import eu.kanade.tachiyomi.feature.migration.state.MigrationCandidateRow
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptions
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourceRow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class BatchMigrationContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val frieren = WorkKey(sourceId = 1L, path = "/frieren")
    private val dandadan = WorkKey(sourceId = 1L, path = "/dandadan")
    private val yotsuba = WorkKey(sourceId = 1L, path = "/yotsuba")
    private val blue = WorkKey(sourceId = 1L, path = "/blue")

    private val options =
        BatchMigrationUiState(
            phase = BatchMigrationPhase.OPTIONS,
            options =
                MigrationOptions(
                    sources =
                        listOf(
                            MigrationSourceRow(id = 2L, name = "MangaDex", language = "en"),
                            MigrationSourceRow(id = 3L, name = "MangaPlus", language = "pt-BR"),
                        ),
                ),
            items = listOf(item(frieren, "Frieren"), item(dandadan, "Dandadan")),
        )

    private val review =
        options.copy(
            phase = BatchMigrationPhase.REVIEW,
            items =
                listOf(
                    item(frieren, "Frieren").copy(
                        status = BatchMigrationStatus.FOUND,
                        destination =
                            MigrationCandidateRow(
                                key = WorkKey(sourceId = 2L, path = "/frieren"),
                                title = "Frieren",
                                chapterCount = 96,
                                sourceName = "MangaDex",
                            ),
                    ),
                    item(yotsuba, "Yotsuba&!").copy(
                        status = BatchMigrationStatus.FOUND,
                        destination =
                            MigrationCandidateRow(
                                key = WorkKey(sourceId = 3L, path = "/yotsuba"),
                                title = "Yotsuba to!",
                                chapterCount = 124,
                                sourceName = "MangaPlus",
                            ),
                    ),
                    item(dandadan, "Dandadan").copy(status = BatchMigrationStatus.NOT_FOUND),
                    item(blue, "Blue Period").copy(status = BatchMigrationStatus.SEARCHING),
                ),
        )

    private val finished =
        review.copy(items = review.items.map { item -> item.copy(status = item.status.finished()) })

    private val report =
        BatchMigrationUiState(
            phase = BatchMigrationPhase.REPORT,
            report =
                BatchMigrationReportSummary(
                    migrated = 1,
                    skipped = 1,
                    failed = 1,
                    totals =
                        MigrationApplySummary(
                            writtenChapters = 120,
                            writtenHistoryEntries = 40,
                            linkedCategories = 1,
                            writtenTracking = 1,
                            downloadsReassociated = 3,
                            downloadsFailed = 0,
                        ),
                    rows =
                        listOf(
                            BatchMigrationReportRow(
                                title = "Frieren",
                                outcome = BatchMigrationOutcomeKind.MIGRATED,
                                destinationTitle = "Frieren",
                            ),
                            BatchMigrationReportRow(title = "Dandadan", outcome = BatchMigrationOutcomeKind.NOT_FOUND),
                            BatchMigrationReportRow(title = "Blue Period", outcome = BatchMigrationOutcomeKind.FAILED),
                        ),
                ),
        )

    @Test
    fun startSendsStartEvent() {
        val events = mutableListOf<BatchMigrationEvent>()

        show(options, onEvent = { event -> events += event })
        composeRule.onNodeWithContentDescription("Start").performClick()

        assertEquals(listOf<BatchMigrationEvent>(BatchMigrationEvent.StartClicked), events)
    }

    @Test
    fun reviewShowsProgressAndEachStatus() {
        show(review)

        composeRule.onNodeWithText("Migrate (3/4)").assertIsDisplayed()
        composeRule.onNodeWithText("Old source 120, no alternative").assertIsDisplayed()
        composeRule.onNodeWithText("Old source 120, searching…").assertIsDisplayed()
    }

    @Test
    fun whatWasFoundCanGoBeforeTheSearchEnds() {
        val events = mutableListOf<BatchMigrationEvent>()

        show(review, onEvent = { event -> events += event })
        composeRule.onNodeWithContentDescription("Move 2 series").performClick()

        assertEquals(listOf<BatchMigrationEvent>(BatchMigrationEvent.ApplyAllClicked(MigrationMode.MOVE)), events)
    }

    @Test
    fun confirmationNamesTheSkippedWorks() {
        val events = mutableListOf<BatchMigrationEvent>()

        show(finished.copy(confirmingMode = MigrationMode.MOVE), onEvent = { event -> events += event })
        composeRule
            .onNodeWithText("2 series without a destination will be skipped.", substring = true)
            .assertIsDisplayed()
        composeRule.onNode(hasText("Move") and hasAnyAncestor(isDialog())).performClick()

        assertEquals(listOf<BatchMigrationEvent>(BatchMigrationEvent.ApplyConfirmed), events)
    }

    @Test
    fun backDuringReviewAsksToStop() {
        val events = mutableListOf<BatchMigrationEvent>()

        show(review, onEvent = { event -> events += event })
        composeRule.onNodeWithContentDescription("Back").performClick()

        assertEquals(listOf<BatchMigrationEvent>(BatchMigrationEvent.StopRequested), events)
    }

    @Test
    fun reportListsEveryWorkAndCallsDone() {
        var done = 0

        show(report, onDone = { done += 1 })
        composeRule.onNodeWithText("Migration finished").assertIsDisplayed()
        composeRule.onNodeWithText("Works").assertIsDisplayed()
        composeRule.onNodeWithText("Migrated to Frieren").assertIsDisplayed()
        composeRule.onNodeWithText("Back to library").performClick()

        assertEquals(1, done)
    }

    @Test
    fun loadingShowsALabel() {
        show(BatchMigrationUiState(phase = BatchMigrationPhase.LOADING))

        composeRule.onNodeWithContentDescription("Loading library works…").assertIsDisplayed()
    }

    @Test
    fun aRowSaysWhereTheWorkGoesAndWhatItLoses() {
        show(review)

        composeRule
            .onNodeWithContentDescription("Old source 120, to MangaDex 96, 24 fewer", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun theOptionsOpenAgainFromTheList() {
        val events = mutableListOf<BatchMigrationEvent>()

        show(review, onEvent = { event -> events += event })
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Search options").performClick()

        assertEquals(listOf<BatchMigrationEvent>(BatchMigrationEvent.OptionsRequested), events)
    }

    @Test
    fun backFromTheOptionsReturnsToTheList() {
        val events = mutableListOf<BatchMigrationEvent>()

        show(options.copy(isListBehind = true), onEvent = { event -> events += event })
        composeRule.onNodeWithContentDescription("Back").performClick()

        assertEquals(listOf<BatchMigrationEvent>(BatchMigrationEvent.OptionsClosed), events)
    }

    @Test
    fun manualSearchShowsALabeledPreparingState() {
        showManual(BatchManualSearch(item = frieren, query = "Frieren", isPreparing = true))

        composeRule.onNodeWithContentDescription("Loading chapters…").assertIsDisplayed()
    }

    @Test
    fun manualSearchWithoutChaptersShowsAnError() {
        showManual(BatchManualSearch(item = frieren, query = "Frieren", hasNoChapters = true))

        composeRule
            .onNodeWithText("No chapters found, this series cannot be used for migration")
            .assertIsDisplayed()
    }

    @Test
    fun manualSearchFailureOffersRetry() {
        val events = mutableListOf<BatchMigrationEvent>()

        showManual(BatchManualSearch(item = frieren, query = "Frieren", hasFailed = true), onEvent = { events += it })
        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(listOf<BatchMigrationEvent>(BatchMigrationEvent.ManualQuerySubmitted), events)
    }

    @Test
    fun manualSearchWithoutResultsShowsAnEmptyState() {
        showManual(BatchManualSearch(item = frieren, query = "Frieren"))

        composeRule.onNodeWithText("No matching work in the installed sources.").assertIsDisplayed()
    }

    @Test
    fun batchOptionsLight() {
        show(options)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun batchReviewLight() {
        show(review)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun batchReviewDark() {
        show(review, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun batchReviewPortuguese() {
        show(review)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun batchReviewLargeFont() {
        show(review)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun batchReportLight() {
        show(report)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun batchOptionsPortuguese() {
        show(options)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun batchOptionsDark() {
        show(options, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun batchOptionsLargeFont() {
        show(options)
        composeRule.onRoot().captureRoboImage()
    }

    private fun item(
        key: WorkKey,
        title: String,
    ): BatchMigrationItem = BatchMigrationItem(key = key, title = title, sourceName = "Old source", chapterCount = 120)

    private fun BatchMigrationStatus.finished(): BatchMigrationStatus =
        if (this == BatchMigrationStatus.SEARCHING) BatchMigrationStatus.SKIPPED else this

    private fun show(
        state: BatchMigrationUiState,
        darkTheme: Boolean = false,
        onEvent: (BatchMigrationEvent) -> Unit = {},
        onDone: () -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                BatchMigrationContent(state = state, onEvent = onEvent, onDone = onDone, onBack = {})
            }
        }
    }

    private fun showManual(
        search: BatchManualSearch,
        onEvent: (BatchMigrationEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                BatchManualSearchContent(
                    search = search,
                    title = "Frieren",
                    onEvent = onEvent,
                )
            }
        }
    }
}
