package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.state.MigrationApplySummary
import eu.kanade.tachiyomi.feature.migration.state.MigrationCandidateRow
import eu.kanade.tachiyomi.feature.migration.state.MigrationConflictKind
import eu.kanade.tachiyomi.feature.migration.state.MigrationConflictRow
import eu.kanade.tachiyomi.feature.migration.state.MigrationError
import eu.kanade.tachiyomi.feature.migration.state.MigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptions
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptionsEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationPlanSummary
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourceMatch
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourceRow
import eu.kanade.tachiyomi.feature.migration.state.MigrationUiState
import eu.kanade.tachiyomi.feature.migration.state.reduce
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
class MigrationContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val destination = WorkKey(sourceId = 2L, path = "/dest")
    private val candidate =
        MigrationCandidateRow(
            key = destination,
            title = "Destination Title",
            author = "Ana",
            chapterCount = 3,
        )
    private val onlineDestination = WorkKey(sourceId = 3L, path = "/online")
    private val onlineCandidate =
        MigrationCandidateRow(
            key = onlineDestination,
            title = "Online Title",
            author = "Ana",
            sourceName = "MangaDex",
        )
    private val plan =
        MigrationPlanSummary(
            destinationTitle = "Destination Title",
            chapters = 2,
            history = 1,
            categories = listOf("Lidos"),
            tracking = 0,
            downloads = 0,
            unmatchedChapters = 0,
            conflicts =
                listOf(
                    MigrationConflictRow(
                        kind = MigrationConflictKind.EXISTING_HISTORY,
                        target = "/dest/1",
                    ),
                ),
        )
    private val loaded =
        MigrationUiState(
            isLoading = false,
            sourceTitle = "Source Title",
            sourceKind = MediaKind.MANGA,
            candidates = listOf(candidate),
        )
    private val planned =
        loaded.copy(
            selectedDestination = destination,
            mode = MigrationMode.MOVE,
            plan = plan,
        )
    private val noSources = MigrationOptionsEvent.SourcesMatched(MigrationSourceMatch.NONE)
    private val choosing =
        loaded.copy(
            isChoosingOptions = true,
            options =
                MigrationOptions(
                    sources = listOf(MigrationSourceRow(id = 2L, name = "MangaDex", language = "en")),
                ),
        )
    private val result =
        MigrationApplySummary(
            destinationTitle = "Destination Title",
            writtenChapters = 2,
            writtenHistoryEntries = 1,
            linkedCategories = 1,
            writtenTracking = 0,
            downloadsReassociated = 0,
            downloadsFailed = 0,
        )

    @Test
    fun selectingCandidateSendsDestinationEvent() {
        val events = mutableListOf<MigrationEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithText("Destination Title").performClick()

        assertEquals(listOf<MigrationEvent>(MigrationEvent.DestinationSelected(destination)), events)
    }

    @Test
    fun selectingCopySendsModeEvent() {
        val events = mutableListOf<MigrationEvent>()

        show(loaded, onEvent = { events += it })
        scrollTo("Copy")
        composeRule.onNodeWithText("Copy").performClick()

        assertEquals(
            listOf<MigrationEvent>(MigrationEvent.ModeSelected(MigrationMode.COPY)),
            events.filterIsInstance<MigrationEvent.ModeSelected>(),
        )
    }

    @Test
    fun confirmAsksBeforeApplying() {
        val events = mutableListOf<MigrationEvent>()

        show(planned, onEvent = { events += it })
        scrollTo("Move to destination")
        composeRule.onNodeWithText("Move to destination").performClick()

        assertEquals(listOf<MigrationEvent>(MigrationEvent.ConfirmRequested), events)
    }

    @Test
    fun confirmDialogSendsApplyRequest() {
        val events = mutableListOf<MigrationEvent>()

        show(planned.copy(isConfirming = true), onEvent = { events += it })
        composeRule.onNodeWithText("Move to Destination Title?").assertIsDisplayed()
        composeRule.onNode(hasText("Move") and hasAnyAncestor(isDialog())).performClick()

        assertEquals(listOf<MigrationEvent>(MigrationEvent.ApplyRequested), events)
    }

    @Test
    fun confirmDialogCancelSendsDismiss() {
        val events = mutableListOf<MigrationEvent>()

        show(planned.copy(isConfirming = true), onEvent = { events += it })
        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals(listOf<MigrationEvent>(MigrationEvent.ConfirmDismissed), events)
    }

    @Test
    fun selectingOnlineCandidateSendsDestinationEvent() {
        val events = mutableListOf<MigrationEvent>()

        show(loaded.copy(onlineCandidates = listOf(onlineCandidate)), onEvent = { events += it })
        composeRule.onNodeWithText("Online Title").performClick()

        assertEquals(listOf<MigrationEvent>(MigrationEvent.DestinationSelected(onlineDestination)), events)
    }

    @Test
    fun onlineFailureShowsRetryAndSendsRetryEvent() {
        val events = mutableListOf<MigrationEvent>()

        show(loaded.copy(hasOnlineSearchFailed = true), onEvent = { events += it })
        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(listOf<MigrationEvent>(MigrationEvent.OnlineSearchRequested), events)
    }

    @Test
    fun onlineFailedSourcesNoteShowsTheCount() {
        show(loaded.copy(onlineFailedSources = 2))

        composeRule.onNodeWithText("2 sources did not respond.").assertIsDisplayed()
    }

    @Test
    fun planShowsCountsAndConflictDetails() {
        show(planned)

        scrollTo("2 chapters to merge")
        composeRule.onNodeWithText("2 chapters to merge").assertIsDisplayed()
        scrollTo("1 history entry to merge")
        composeRule.onNodeWithText("1 history entry to merge").assertIsDisplayed()
        composeRule
            .onNodeWithTag(MIGRATION_LIST_TAG)
            .performScrollToNode(hasText("History for /dest/1 differs.", substring = true))
        composeRule.onNodeWithText("History for /dest/1 differs.", substring = true).assertIsDisplayed()
    }

    @Test
    fun rejectedPlanShowsErrorAndDisablesConfirm() {
        show(loaded.copy(selectedDestination = destination, error = MigrationError.FORMAT_MISMATCH))

        scrollTo("Source and destination have different formats.")
        composeRule.onNodeWithText("Source and destination have different formats.").assertIsDisplayed()
    }

    @Test
    fun destinationFetchFailureShowsErrorAndDisablesConfirm() {
        show(loaded.copy(selectedDestination = destination, error = MigrationError.DESTINATION_FETCH_FAILED))

        composeRule
            .onNodeWithTag(MIGRATION_LIST_TAG)
            .performScrollToNode(hasText("Could not load the destination", substring = true))
        composeRule
            .onNodeWithText("Could not load the destination from the online source.", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun missingStateShowsMessage() {
        show(MigrationUiState(isLoading = false, isMissing = true))

        composeRule.onNodeWithText("This entry is no longer in the library.").assertIsDisplayed()
    }

    @Test
    fun loadingShowsALabel() {
        show(MigrationUiState())

        composeRule.onNodeWithContentDescription("Loading migration…").assertIsDisplayed()
    }

    @Test
    fun emptyCandidatesAndOnlineSearchUseEmptyStates() {
        show(loaded.copy(candidates = emptyList()))

        composeRule.onNodeWithText("No similar work found in the library.").assertIsDisplayed()
        scrollTo("No matching work in the installed sources.")
        composeRule.onNodeWithText("No matching work in the installed sources.").assertIsDisplayed()
    }

    @Test
    fun onlineSearchShowsALabeledLoadingState() {
        show(loaded.copy(isSearchingOnline = true))

        composeRule
            .onNodeWithTag(MIGRATION_LIST_TAG)
            .performScrollToNode(hasContentDescription("Searching installed sources…"))
        composeRule.onNodeWithContentDescription("Searching installed sources…").assertIsDisplayed()
    }

    @Test
    fun planningShowsALabeledLoadingState() {
        show(loaded.copy(selectedDestination = destination, isPlanning = true))

        composeRule
            .onNodeWithTag(MIGRATION_LIST_TAG)
            .performScrollToNode(hasContentDescription("Building plan…"))
        composeRule.onNodeWithContentDescription("Building plan…").assertIsDisplayed()
    }

    @Test
    fun resultActionCallsDone() {
        var done = 0

        show(MigrationUiState(isLoading = false, result = result), onDone = { done += 1 })
        composeRule.onNodeWithText("Back to library").performClick()

        assertEquals(1, done)
    }

    @Test
    fun resultShowsReassociatedAndFailedDownloads() {
        show(
            MigrationUiState(
                isLoading = false,
                result = result.copy(downloadsReassociated = 2, downloadsFailed = 1),
            ),
        )

        composeRule.onNodeWithText("2 downloaded chapters linked to the destination").assertIsDisplayed()
        composeRule.onNodeWithText("1 downloaded chapter could not be reassociated").assertIsDisplayed()
    }

    @Test
    fun dontMigrateLeavesWithoutApplying() {
        val events = mutableListOf<MigrationEvent>()
        var backs = 0

        show(planned, onEvent = { events += it }, onBack = { backs += 1 })
        scrollTo("Don't migrate")
        composeRule.onNodeWithText("Don't migrate").performClick()

        assertEquals(1, backs)
        assertEquals(emptyList<MigrationEvent>(), events)
    }

    @Test
    fun theSourcesActionOpensThePreMigrationStep() {
        val events = mutableListOf<MigrationEvent>()

        show(loaded.copy(options = choosing.options), onEvent = { events += it })
        composeRule.onNodeWithText("Sources").performClick()

        assertEquals(listOf<MigrationEvent>(MigrationEvent.OptionsRequested), events)
    }

    @Test
    fun thePreMigrationMenuMatchesPinnedSources() {
        val events = mutableListOf<MigrationEvent>()

        show(choosing, onEvent = { events += it })
        composeRule.onNodeWithContentDescription("Pick sources").performClick()
        composeRule.onNodeWithText("Match pinned sources").performClick()

        assertEquals(
            listOf<MigrationEvent>(
                MigrationEvent.Options(MigrationOptionsEvent.SourcesMatched(MigrationSourceMatch.PINNED)),
            ),
            events,
        )
    }

    @Test
    fun startNeedsAPickedSource() {
        show(choosing.copy(options = choosing.options.reduce(noSources)))

        composeRule.onNodeWithText("Start").assertIsNotEnabled()
    }

    @Test
    fun migrationLoading() {
        show(MigrationUiState())
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun migrationEmpty() {
        show(MigrationUiState(isLoading = false, sourceTitle = "Source Title", candidates = emptyList()))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun migrationPlanLight() {
        show(planned)
        composeRule.onNodeWithTag(MIGRATION_LIST_TAG).performScrollToNode(hasText("Move to destination"))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun migrationPlanDark() {
        show(planned, darkTheme = true)
        composeRule.onNodeWithTag(MIGRATION_LIST_TAG).performScrollToNode(hasText("Move to destination"))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun migrationOnline() {
        show(
            loaded.copy(
                onlineCandidates = listOf(onlineCandidate),
                onlineFailedSources = 1,
            ),
        )
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun migrationError() {
        show(loaded.copy(selectedDestination = destination, error = MigrationError.FORMAT_MISMATCH))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun migrationResult() {
        show(MigrationUiState(isLoading = false, result = result))
        composeRule.onRoot().captureRoboImage()
    }

    private fun scrollTo(text: String) {
        composeRule.onNodeWithTag(MIGRATION_LIST_TAG).performScrollToNode(hasText(text))
    }

    private fun show(
        state: MigrationUiState,
        darkTheme: Boolean = false,
        onEvent: (MigrationEvent) -> Unit = {},
        onDone: () -> Unit = {},
        onBack: () -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                MigrationContent(state = state, onEvent = onEvent, onDone = onDone, onBack = onBack)
            }
        }
    }
}
