package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryListSettings
import eu.kanade.tachiyomi.feature.manga.state.EntryReadingTarget
import eu.kanade.tachiyomi.feature.manga.state.EntrySelection
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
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
class EntryContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val loaded =
        EntryUiState(
            isLoading = false,
            title = "Blue Period",
            kind = MediaKind.MANGA,
            isFavorite = true,
            readingTarget = EntryReadingTarget(chapterPath = "/2", number = "2", isResume = true),
            chapters =
                listOf(
                    EntryChapterRow(path = "/3", title = "Chapter 3", isRead = false, position = 0),
                    EntryChapterRow(path = "/2", title = "Chapter 2", isRead = false, position = 4),
                    EntryChapterRow(path = "/1", title = "Chapter 1", isRead = true, position = 0),
                ),
        )

    @Test
    fun chaptersShowReadStateAndSavedPage() {
        show(loaded)

        composeRule.onNodeWithText("Chapter 3").assertExists()
        composeRule.onNodeWithText("Page 5").assertExists()
        composeRule.onNodeWithText("Read").assertExists()
    }

    @Test
    fun clickingAChapterReportsItsPath() {
        val clicked = mutableListOf<String>()

        show(loaded, actions = EntryActions(onChapterClick = { clicked += it }))
        composeRule.onNodeWithText("Chapter 2").performClick()

        assertEquals(listOf("/2"), clicked)
    }

    @Test
    fun migrateActionReportsClick() {
        var clicks = 0

        show(loaded, actions = EntryActions(onMigrate = { clicks += 1 }))
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Migrate").performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun topBarAndOverflowSendTheirEvents() {
        val work = mutableListOf<EntryWorkEvent>()
        val chapters = mutableListOf<EntryChapterEvent>()

        show(loaded, actions = EntryActions(onWorkEvent = { work += it }, onChapterEvent = { chapters += it }))
        composeRule.onNodeWithText("In library").performClick()
        composeRule.onNodeWithText("Remove from library").performClick()
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Refresh").performClick()

        assertEquals(listOf(EntryWorkEvent.FavoriteToggled, EntryWorkEvent.Refreshed), work)
        assertEquals(emptyList<EntryChapterEvent>(), chapters)
    }

    @Test
    fun theTopBarHasBackSearchDownloadAndOverflow() {
        show(loaded)

        listOf("Back", "Search chapters", "Download", "More options").forEach { label ->
            composeRule.onAllNodesWithContentDescription(label)[0].assertIsDisplayed()
        }
    }

    @Test
    fun onePickedChapterOffersItsMenu() {
        val chapters = mutableListOf<EntryChapterEvent>()
        val picked = loaded.copy(selection = EntrySelection(paths = setOf("/3")))

        show(picked, actions = EntryActions(onChapterEvent = { chapters += it }))
        composeRule.onNodeWithContentDescription("Chapter options").performClick()
        composeRule.onNodeWithText("Mark previous as read").performClick()

        assertEquals(listOf(EntryChapterEvent.PreviousMarked(path = "/3", isRead = true)), chapters)
    }

    @Test
    fun readButtonOpensTheTargetChapter() {
        val clicked = mutableListOf<String>()

        show(loaded, actions = EntryActions(onChapterClick = { clicked += it }))
        composeRule.onNodeWithText("Continue: chapter 2", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag(ENTRY_READ_BUTTON_TAG).performClick()

        assertEquals(listOf("/2"), clicked)
    }

    @Test
    fun hiddenTitlesShowTheChapterNumber() {
        show(
            loaded.copy(
                chapters =
                    listOf(
                        EntryChapterRow(path = "/9", title = "Finale", isRead = false, position = 0, number = "9"),
                    ),
                listSettings = EntryListSettings(shown = ChapterListSettings(isTitleHidden = true)),
            ),
        )

        composeRule.onNodeWithText("Chapter 9").assertExists()
        composeRule.onNodeWithText("Finale").assertDoesNotExist()
    }

    @Test
    fun missingEntryShowsItsMessage() {
        show(EntryUiState(isLoading = false, isMissing = true))

        composeRule.onNodeWithText("This entry is no longer in the library.").assertIsDisplayed()
    }

    @Test
    fun entryContentLight() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun entryContentDark() {
        show(loaded, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun entryEmpty() {
        show(EntryUiState(isLoading = false, title = "Blue Period"))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun entryMissing() {
        show(EntryUiState(isLoading = false, isMissing = true))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun entryLoading() {
        show(EntryUiState())
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: EntryUiState,
        darkTheme: Boolean = false,
        actions: EntryActions = EntryActions(),
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                EntryContent(state = state, actions = actions)
            }
        }

        // The screen's entry animations must have ended, or a capture taken early is blank.
        composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
    }

    private companion object {
        const val SETTLE_MILLIS = 1_000L
    }
}
