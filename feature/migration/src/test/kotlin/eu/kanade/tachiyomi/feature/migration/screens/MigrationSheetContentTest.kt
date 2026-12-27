package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performSemanticsAction
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationFlags
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.components.MIGRATION_QUERY_TAG
import eu.kanade.tachiyomi.feature.migration.state.MigrationCandidateRow
import eu.kanade.tachiyomi.feature.migration.state.MigrationError
import eu.kanade.tachiyomi.feature.migration.state.MigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptions
import eu.kanade.tachiyomi.feature.migration.state.MigrationPage
import eu.kanade.tachiyomi.feature.migration.state.MigrationPlanSummary
import eu.kanade.tachiyomi.feature.migration.state.MigrationSettingsValues
import eu.kanade.tachiyomi.feature.migration.state.MigrationSide
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourceRow
import eu.kanade.tachiyomi.feature.migration.state.MigrationUiState
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
@OptIn(ExperimentalRoborazziApi::class)
class MigrationSheetContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    // The dates are told from the clock Robolectric gives the platform, which starts at the epoch.
    private val now = TimeUnit.DAYS.toMillis(30)

    private val work =
        MigrationSide(
            key = WorkKey(sourceId = 1L, path = "/blue"),
            title = "Blue Period",
            sourceName = "MangaDex",
            chapterCount = 48,
            lastChapterDate = now - TimeUnit.DAYS.toMillis(5),
            sourceLanguage = "en",
            readCount = 40,
        )

    private val destination =
        MigrationSide(
            key = WorkKey(sourceId = 2L, path = "/blue"),
            title = "Blue Period",
            sourceName = "MangaPlus",
            chapterCount = 52,
            lastChapterDate = now - TimeUnit.DAYS.toMillis(2),
            sourceLanguage = "pt-BR",
            readCount = 40,
        )

    private val found =
        MigrationUiState(
            isLoading = false,
            work = work,
            destination = destination,
            libraryRows = listOf(row(sourceId = 4L, source = "Batoto", chapters = 30)),
            onlineRows =
                listOf(
                    row(sourceId = 2L, source = "MangaPlus"),
                    row(sourceId = 3L, source = "Comick"),
                ),
            failedSources = 1,
            query = "Blue Period",
            plan =
                MigrationPlanSummary(
                    readCount = 40,
                    history = 38,
                    categories = 2,
                    tracking = 2,
                    unmatched = listOf("12.5", "20.5", "33.5", "40.5"),
                    downloadsLeft = 12,
                ),
            options =
                MigrationOptions(
                    values = MigrationSettingsValues(flags = MigrationFlags(hasDownloads = false)),
                    sources =
                        listOf(
                            MigrationSourceRow(id = 2L, name = "MangaPlus", language = "pt-BR"),
                            MigrationSourceRow(id = 3L, name = "Comick", language = "en"),
                        ),
                ),
        )

    private val searching = found.copy(destination = null, onlineRows = emptyList(), plan = null, isSearching = true)

    @Before
    fun setClock() {
        ShadowSystemClock.advanceBy(Duration.ofMillis(now))
    }

    @Test
    fun eachFactIsReadAsOneSentence() {
        show(found)

        composeRule.onNodeWithContentDescription("Chapters. MangaDex: 48. MangaPlus: 52.").assertIsDisplayed()
        composeRule.onNodeWithText("Everything except downloads").assertIsDisplayed()
        composeRule.onNodeWithText("2 others found, 1 source did not answer").assertIsDisplayed()
    }

    @Test
    fun theButtonsWaitForThePlan() {
        show(searching)

        composeRule.onNodeWithText("Move").assertIsNotEnabled()
        composeRule.onNodeWithText("Copy").assertIsNotEnabled()
    }

    @Test
    fun moveAsksFirst() {
        val events = show(found)

        composeRule.onNodeWithText("Move").assertIsEnabled().performClick()

        assertEquals(listOf<MigrationEvent>(MigrationEvent.ConfirmRequested(MigrationMode.MOVE)), events)
    }

    @Test
    fun theConfirmationSaysWhatStaysBehind() {
        val events = show(found.copy(confirming = MigrationMode.MOVE))

        composeRule.onNodeWithText("Move to MangaPlus?").assertIsDisplayed()
        composeRule
            .onNodeWithText("40 read, 38 history entries, 2 categories, and 2 trackers go along.")
            .assertIsDisplayed()
        composeRule
            .onNodeWithText("4 chapters have no match at the destination: 12.5, 20.5, 33.5, and 40.5.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("12 downloads stay behind.").assertIsDisplayed()
        composeRule.onNode(hasText("Move") and hasAnyAncestor(isDialog())).performClick()

        assertEquals(listOf<MigrationEvent>(MigrationEvent.ApplyRequested), events)
    }

    @Test
    fun aCopyLeavesTheDownloadsWhereTheyAre() {
        show(found.copy(confirming = MigrationMode.COPY))

        composeRule.onNodeWithText("The series stays on MangaDex too.").assertIsDisplayed()
        composeRule.onNodeWithText("12 downloads stay behind.").assertDoesNotExist()
    }

    @Test
    fun anotherDestinationIsPickedFromItsPage() {
        val events = show(found.copy(page = MigrationPage.DESTINATIONS))

        composeRule.onNodeWithText("Comick · Yamaguchi").performClick()
        composeRule.onNodeWithTag(MIGRATION_QUERY_TAG).performImeAction()
        composeRule.onNodeWithText("Sources").performClick()
        composeRule.onNodeWithContentDescription("Back").performClick()

        assertEquals(
            listOf(
                MigrationEvent.DestinationSelected(WorkKey(sourceId = 3L, path = "/blue")),
                MigrationEvent.QuerySubmitted,
                MigrationEvent.PageOpened(MigrationPage.SOURCES),
                MigrationEvent.PageOpened(MigrationPage.WORKS),
            ),
            events,
        )
    }

    @Test
    fun aFailedReadOffersAnotherTry() {
        val events = show(found.copy(plan = null, error = MigrationError.DESTINATION_FETCH_FAILED))

        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(listOf<MigrationEvent>(MigrationEvent.PlanRetried), events)
    }

    @Test
    fun aMissingWorkSaysSo() {
        show(MigrationUiState(isLoading = false, isMissing = true))

        composeRule.onNodeWithText("This entry is no longer in the library.").assertIsDisplayed()
    }

    @Test
    fun migrationWorksLight() {
        show(found)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun migrationWorksPortuguese() {
        show(found)
        composeRule
            .onNodeWithText("O que levar", useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun migrationWorksDark() {
        show(state = found, isDark = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun migrationWorksLargeFont() {
        show(found)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun migrationCarryOpen() {
        show(found)
        composeRule.onNodeWithText("O que levar").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("Histórico").assertIsDisplayed()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun migrationSearching() {
        show(searching)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun migrationFewerChapters() {
        show(
            found.copy(
                destination = destination.copy(title = "Blue Period: Full Color", chapterCount = 12),
                error = MigrationError.APPLY_FAILED,
            ),
        )
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun migrationConfirmPortuguese() {
        show(found.copy(confirming = MigrationMode.MOVE))
        composeRule.onNodeWithText("Mover para MangaPlus?").assertIsDisplayed()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun migrationDestinationsPortuguese() {
        show(found.copy(page = MigrationPage.DESTINATIONS))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun migrationSourcesPage() {
        show(found.copy(page = MigrationPage.SOURCES))
        composeRule.onRoot().captureRoboImage()
    }

    private fun row(
        sourceId: Long,
        source: String,
        chapters: Int = 0,
    ): MigrationCandidateRow =
        MigrationCandidateRow(
            key = WorkKey(sourceId = sourceId, path = "/blue"),
            title = "Blue Period",
            author = "Yamaguchi",
            chapterCount = chapters,
            sourceName = source,
        )

    private fun show(
        state: MigrationUiState,
        isDark: Boolean = false,
    ): List<MigrationEvent> {
        val events = mutableListOf<MigrationEvent>()

        composeRule.setContent {
            TachiTheme(darkTheme = isDark, dynamicColor = false) {
                Surface { MigrationSheetContent(state = state, onEvent = { event -> events += event }) }
            }
        }

        return events
    }
}
