package eu.kanade.tachiyomi.feature.manga.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ChapterTriState
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_COVER_TAG
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_DESCRIPTION_TOGGLE_TAG
import eu.kanade.tachiyomi.feature.manga.state.EntryBulkAction
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryDetailsService
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryHeader
import eu.kanade.tachiyomi.feature.manga.state.EntryListEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryListSettings
import eu.kanade.tachiyomi.feature.manga.state.EntryReadingTarget
import eu.kanade.tachiyomi.feature.manga.state.EntryScanlators
import eu.kanade.tachiyomi.feature.manga.state.EntrySelection
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryServicePick
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryTrackingEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
import eu.kanade.tachiyomi.feature.manga.state.ReadButtonSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    private val topBarButtons = listOf("Back", "Download", "More options")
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

    private val filtered =
        loaded.copy(
            listSettings =
                EntryListSettings(
                    shown =
                        ChapterListSettings(
                            unread = ChapterTriState.EXCLUDE,
                            downloaded = ChapterTriState.INCLUDE,
                            bookmarked = ChapterTriState.EXCLUDE,
                        ),
                ),
            scanlators = EntryScanlators(order = listOf("Alpha", "Beta"), hidden = setOf("Beta")),
            filteredOut = 45,
        )

    @Test
    fun chaptersShowReadStateAndSavedPage() {
        show(loaded)

        composeRule.onNodeWithText("Chapter 3").assertExists()
        composeRule.onNodeWithText("Page 5").assertExists()
        composeRule.onNodeWithText("Read").assertExists()
    }

    @Test
    fun aChapterRowAtRestDrawsNothingBehindItUntilItIsSwiped() {
        show(loaded)

        composeRule.onNodeWithTag(CHAPTER_SWIPE_BACKGROUND_TAG, useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("Chapter 3").performTouchInput {
            down(center)
            moveBy(Offset(x = -width / 3f, y = 0f))
        }

        composeRule.onAllNodesWithTag(CHAPTER_SWIPE_BACKGROUND_TAG, useUnmergedTree = true).onFirst().assertExists()
    }

    @Test
    fun theBarNamesTheWorkOnceTheHeaderTitlePassesUnderIt() {
        val chapters =
            List(40) { index ->
                EntryChapterRow(path = "/$index", title = "Chapter $index", isRead = false, position = 0)
            }

        show(loaded.copy(chapters = chapters))
        val title = composeRule.onAllNodesWithText("Blue Period")
        val list = composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG)

        list.performSemanticsAction(SemanticsActions.ScrollBy) { scroll -> assertTrue(scroll(0f, SHORT_SCROLL_PIXELS)) }
        title.assertCountEquals(1)

        list.performSemanticsAction(SemanticsActions.ScrollBy) { scroll -> assertTrue(scroll(0f, TITLE_SCROLL_PIXELS)) }
        title.assertCountEquals(2)
    }

    @Test
    fun theChaptersStayUnderTheCountWhileTheDescriptionUnfolds() {
        var state by mutableStateOf(loaded.copy(header = sampleHeader(description = "A long story. ".repeat(60))))

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntryContent(
                    state = state,
                    actions = EntryActions(onWorkEvent = { state = state.copy(isDescriptionExpanded = true) }),
                )
            }
        }

        composeRule.waitForIdle()
        val gap = { gapUnderCount() }
        val before = gap()

        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag(ENTRY_DESCRIPTION_TOGGLE_TAG).performClick()
        repeat(UNFOLD_FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            assertEquals(before.value, gap().value, 1f)
        }
    }

    private fun gapUnderCount(): Dp =
        composeRule.onNodeWithText("Chapter 3").getUnclippedBoundsInRoot().top -
            composeRule.onNodeWithText("3 chapters").getUnclippedBoundsInRoot().bottom

    @Test
    fun noDescriptionIsSaidOnlyOnceNoneCanStillArrive() {
        var state by mutableStateOf(loaded.copy(isRefreshing = true))

        composeRule.setContent { TachiTheme(dynamicColor = false) { EntryContent(state, EntryActions()) } }

        composeRule.onNodeWithText("No description").assertDoesNotExist()

        state = loaded

        composeRule.onNodeWithText("No description").assertExists()
    }

    @Test
    fun clickingAChapterReportsItsPath() {
        val clicked = mutableListOf<String>()

        show(loaded, actions = EntryActions(onChapterClick = { clicked += it }))
        composeRule.onNodeWithText("Chapter 2").performClick()

        assertEquals(listOf("/2"), clicked)
    }

    @Test
    fun clickingAChapterRowReportsTheVisibleChapters() {
        val opened = mutableListOf<Pair<String, List<String>>>()

        show(loaded, actions = EntryActions(onChapterRowClick = { path, visible -> opened += path to visible }))
        composeRule.onNodeWithText("Chapter 2").performClick()

        val (path, visible) = opened.single()

        assertEquals("/2", path)
        assertTrue("/2" in visible)
    }

    @Test
    fun visibleChapterPathsKeepOnlyChapterRows() {
        val chapters =
            listOf(
                EntryChapterRow(path = "/1", title = "Chapter 1", isRead = false, position = 0),
                EntryChapterRow(path = "/2", title = "Chapter 2", isRead = false, position = 0),
            )

        assertEquals(
            listOf("/2"),
            visibleChapterPaths(visibleKeys = listOf("header", "/2", 42, "/missing"), chapters = chapters),
        )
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
    fun theTopBarHasBackDownloadAndOverflow() {
        show(loaded)

        topBarButtons.forEach { label ->
            composeRule.onAllNodesWithContentDescription(label)[0].assertIsDisplayed().assertIsEnabled()
        }
    }

    // The buttons used to appear only once chapters were loaded, so a slow, empty or failed work had none.
    @Test
    fun theTopBarKeepsItsButtonsInEveryState() {
        var state by mutableStateOf(EntryUiState())

        composeRule.setContent {
            TachiTheme(dynamicColor = false) { EntryContent(state = state, actions = EntryActions()) }
        }

        listOf(
            EntryUiState(),
            EntryUiState(title = "Blue Period"),
            loaded.copy(chapters = emptyList(), readingTarget = null),
            loaded.copy(selection = EntrySelection(paths = setOf("/3"))),
            loaded,
        ).forEach { shown ->
            state = shown
            composeRule.waitForIdle()

            if (!shown.selection.isActive) {
                topBarButtons.forEach { label ->
                    composeRule.onAllNodesWithContentDescription(label)[0].assertIsDisplayed()
                }
            }
        }
    }

    @Test
    fun theTopBarKeepsItsButtonsAfterScrolling() {
        show(loaded.copy(chapters = manyChapters()))
        composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).performScrollToIndex(SCROLLED_INDEX)

        topBarButtons.forEach { label ->
            composeRule.onAllNodesWithContentDescription(label)[0].assertIsDisplayed()
        }
    }

    @Test
    fun aLocalWorkHasNoDownloadButton() {
        show(loaded.copy(header = EntryHeader(isLocal = true)))

        composeRule.onNodeWithContentDescription("More options").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Download").assertDoesNotExist()
    }

    @Test
    fun theTrackingSubmenuTakesTheMenusPlaceAndGoesBack() {
        val work = mutableListOf<EntryWorkEvent>()

        show(loaded, actions = EntryActions(onWorkEvent = { work += it }, tracking = EntryTracking(linkedCount = 1)))
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onAllNodesWithText("Tracking").onLast().performClick()
        composeRule.onNodeWithText("Refresh tracking").assertExists()
        composeRule.onNodeWithText("Migrate").assertDoesNotExist()
        composeRule.onAllNodesWithContentDescription("Back").onLast().performClick()
        composeRule.onNodeWithText("Migrate").assertExists()
        composeRule.onAllNodesWithText("Tracking").onLast().performClick()
        composeRule.onNodeWithText("Refresh tracking").performClick()

        assertEquals(listOf<EntryWorkEvent>(EntryTrackingEvent.Refreshed), work)
    }

    @Test
    fun theTrackingSubmenuSendsEachAction() {
        val work = mutableListOf<EntryWorkEvent>()

        show(loaded, actions = EntryActions(onWorkEvent = { work += it }, tracking = EntryTracking()))
        listOf("Preferred service for details", "Sync details from trackers").forEach { label ->
            composeRule.onNodeWithContentDescription("More options").performClick()
            composeRule.onAllNodesWithText("Tracking").onLast().performClick()
            composeRule.onNodeWithText(label).performClick()
        }

        assertEquals(
            listOf<EntryWorkEvent>(
                EntryTrackingEvent.PreferredServiceRequested,
                EntryTrackingEvent.DetailsSyncRequested,
            ),
            work,
        )
    }

    @Test
    fun thePreferredServiceIsPickedFromItsSheet() {
        val work = mutableListOf<EntryWorkEvent>()
        val pick = EntryServicePick(services = listOf(EntryDetailsService(id = 2, name = "AniList")), selected = 0)

        show(loaded.copy(servicePick = pick), actions = EntryActions(onWorkEvent = { work += it }))
        composeRule.onNodeWithText("AniList").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<EntryWorkEvent>(EntryTrackingEvent.PreferredServicePicked(2)), work)
    }

    @Test
    fun trackingIsNotRefreshedWithoutALinkedTracker() {
        show(loaded, actions = EntryActions(tracking = EntryTracking()))
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onAllNodesWithText("Tracking").onLast().performClick()

        composeRule.onNodeWithText("Refresh tracking").assertIsNotEnabled()
    }

    @Test
    fun theDownloadMenuRemovesDownloadsInItsPlace() {
        val downloaded = loaded.copy(downloads = mapOf("/3" to ChapterDownload(ChapterDownloadStatus.DOWNLOADED)))
        val ranges = mutableListOf<EntrySelectionEvent>()

        show(downloaded, actions = EntryActions(onSelectionEvent = { ranges += it }))
        composeRule.onAllNodesWithContentDescription("Download").onLast().performClick()
        composeRule.onNodeWithText("All unread chapters").assertExists()
        composeRule.onNodeWithText("Remove downloads").performClick()
        composeRule.onNodeWithText("All unread chapters").assertDoesNotExist()
        composeRule.onNodeWithText("Custom range").performClick()

        assertEquals(
            listOf<EntrySelectionEvent>(EntrySelectionEvent.RangeStarted(EntryBulkAction.DELETE_DOWNLOAD)),
            ranges,
        )
    }

    @Test
    fun withoutDownloadsThereIsNothingToRemove() {
        show(loaded)
        composeRule.onAllNodesWithContentDescription("Download").onLast().performClick()

        composeRule.onNodeWithText("Remove downloads").assertIsNotEnabled()
    }

    @Test
    fun aKnownTitleShowsWhileTheWorkLoads() {
        show(EntryUiState(title = "Blue Period"))

        composeRule.onNodeWithText("Blue Period").assertIsDisplayed()
        composeRule.onNodeWithText("Source not installed").assertDoesNotExist()
    }

    @Test
    fun aLongPressOnTheCoverOffersCopy() {
        show(loaded.copy(header = sampleHeader()))
        composeRule.onNodeWithTag(ENTRY_COVER_TAG).performTouchInput { longClick() }

        composeRule.onNodeWithText("Copy cover").assertExists()
        composeRule.onNodeWithText("Paste cover").assertDoesNotExist()
    }

    @Test
    fun pasteOpensTheEditorWithTheClipboardsPicture() {
        val edits = mutableListOf<EntryEditEvent>()

        copyPicture()
        show(loaded.copy(header = sampleHeader()), actions = EntryActions(onEditEvent = { edits += it }))
        composeRule.onNodeWithTag(ENTRY_COVER_TAG).performTouchInput { longClick() }
        composeRule.onNodeWithText("Paste cover").performClick()

        assertEquals(listOf<EntryEditEvent>(EntryEditEvent.OpenedWithCover("content://clip/cover")), edits)
    }

    @Test
    fun aWorkOutsideTheLibraryTakesNoPastedCover() {
        copyPicture()
        show(loaded.copy(header = sampleHeader(), isFavorite = false))
        composeRule.onNodeWithTag(ENTRY_COVER_TAG).performTouchInput { longClick() }

        composeRule.onNodeWithText("Paste cover").assertDoesNotExist()
    }

    @Test
    fun theFullCoverOffersReplaceForALibraryWork() {
        show(loaded.copy(header = sampleHeader()))
        composeRule.onNodeWithTag(ENTRY_COVER_TAG).performClick()

        listOf("Save", "Share", "Replace").forEach { label ->
            composeRule.onAllNodesWithText(label).onLast().assertExists()
        }
    }

    private fun copyPicture() {
        val clip =
            ClipData(
                "Cover",
                arrayOf("image/jpeg"),
                ClipData.Item(Uri.parse("content://clip/cover")),
            )

        ApplicationProvider
            .getApplicationContext<Context>()
            .getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(clip)
    }

    @Test
    fun reducedMotionSwapsTheBarAtOnce() {
        var state by mutableStateOf(loaded)

        composeRule.setContent {
            TachiTheme(dynamicColor = false, reduceMotion = true) {
                EntryContent(state = state, actions = EntryActions())
            }
        }

        composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
        composeRule.mainClock.autoAdvance = false

        composeRule.runOnUiThread {
            state = loaded.copy(selection = EntrySelection(paths = setOf("/3")))
            // The clock is stopped, so nothing else publishes the write.
            Snapshot.sendApplyNotifications()
        }

        // Two frames with the swap at once; the fade takes over twenty.
        repeat(FRAMES_TO_SWAP) { composeRule.mainClock.advanceTimeByFrame() }

        composeRule.onNodeWithContentDescription("Close selection").assertExists()
        composeRule.onNodeWithContentDescription("Back").assertDoesNotExist()
    }

    @Test
    fun onePickedChapterOffersItsMenu() {
        val chapters = mutableListOf<EntryChapterEvent>()
        val picked = loaded.copy(selection = EntrySelection(paths = setOf("/3")))

        show(picked, actions = EntryActions(onChapterEvent = { chapters += it }))
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Mark previous as read").performClick()

        assertEquals(listOf(EntryChapterEvent.PreviousMarked(path = "/3", isRead = true)), chapters)
    }

    @Test
    fun theChapterMenuNamesItsDateAndScanlator() {
        val chapters =
            loaded.chapters.map { row ->
                if (row.path == "/3") {
                    row.copy(uploadDate = "12/01/26", scanlator = "Night Owl", readAt = 1L)
                } else {
                    row
                }
            }

        show(loaded.copy(chapters = chapters, selection = EntrySelection(paths = setOf("/3"))))
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Read ", substring = true, useUnmergedTree = true).assertExists()

        // The row and the menu's header both show it.
        composeRule.onAllNodesWithText("12/01/26 • Night Owl").assertCountEquals(2)
    }

    @Test
    fun readButtonOpensTheTargetChapter() {
        val clicked = mutableListOf<String>()

        show(loaded, actions = EntryActions(onChapterClick = { clicked += it }))
        composeRule.onNodeWithContentDescription("Continue: chapter 2").assertExists()
        composeRule.onNodeWithTag(ENTRY_READ_BUTTON_TAG).performClick()

        assertEquals(listOf("/2"), clicked)
    }

    @Test
    fun theReadButtonShrinksOnTheWayDownAndGrowsOnTheWayUp() {
        show(loaded.copy(chapters = manyChapters()))
        val list = composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG)

        // Shrinking changes the width alone: the label is read out whether the text shows or not.
        val button = composeRule.onNodeWithContentDescription(READ_LABEL)
        val expanded = button.getUnclippedBoundsInRoot().width

        list.performTouchInput { swipeUp() }
        assertTrue(button.getUnclippedBoundsInRoot().width < expanded)

        list.performTouchInput { swipeDown(startY = centerY, endY = centerY + height / 4) }
        button.assertWidthIsEqualTo(expanded)
    }

    @Test
    fun theReadButtonFollowsTheFingerToTheNearestPlace() {
        var state by mutableStateOf(loaded.copy(readButtonSide = ReadButtonSide.END))
        val button = composeRule.onNodeWithTag(ENTRY_READ_BUTTON_TAG)
        val actions =
            EntryActions(
                onListEvent = { event ->
                    if (event is EntryListEvent.ReadButtonMoved) state = state.copy(readButtonSide = event.side)
                },
            )

        composeRule.setContent { TachiTheme(dynamicColor = false) { EntryContent(state = state, actions = actions) } }

        val end = button.getUnclippedBoundsInRoot().left

        button.performTouchInput { swipeLeft(startX = centerX, endX = centerX - width, durationMillis = 2_000) }

        assertEquals(ReadButtonSide.CENTER, state.readButtonSide)
        assertTrue(button.getUnclippedBoundsInRoot().left < end)

        button.performTouchInput { swipeLeft(startX = centerX, endX = centerX - width * 3, durationMillis = 2_000) }

        assertEquals(ReadButtonSide.START, state.readButtonSide)
        assertEquals(16f, button.getUnclippedBoundsInRoot().left.value, 0.5f)
    }

    @Test
    fun theReadButtonFloatsWhereItWasLeft() {
        show(loaded.copy(readButtonSide = ReadButtonSide.START))

        val bounds = composeRule.onNodeWithTag(ENTRY_READ_BUTTON_TAG).getUnclippedBoundsInRoot()

        assertEquals(16f, bounds.left.value, 0.5f)
    }

    @Test
    fun noRoomIsLeftUnderTheLastChapter() {
        val chapters = manyChapters()

        show(loaded.copy(chapters = chapters))
        val list = composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG)

        repeat(10) { list.performTouchInput { swipeUp() } }

        val title = composeRule.onNodeWithText(chapters.last().title).getUnclippedBoundsInRoot()
        val gap = list.getUnclippedBoundsInRoot().bottom - title.bottom

        assertTrue("The list ends $gap under the last title", gap < 40.dp)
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
    fun noFilterSummaryIsShownWithoutActiveFilters() {
        show(loaded)

        composeRule.onNodeWithText("Read, Downloaded", substring = true).assertDoesNotExist()
        composeRule
            .onNodeWithTag(ENTRY_FILTER_BUTTON_TAG)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
        composeRule.onNodeWithTag(ENTRY_FILTER_BADGE_TAG, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun activeChapterFiltersCountTheChaptersAndMarkTheFilterButton() {
        show(filtered)

        composeRule.onNodeWithText("3 of 48 chapters").assertExists()
        composeRule.onNodeWithContentDescription("Filter and sort").assertIsDisplayed()
        composeRule
            .onNodeWithTag(ENTRY_FILTER_BUTTON_TAG)
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    "Read, Downloaded, Not bookmarked, Scanlators",
                ),
            )
        composeRule.onNodeWithTag(ENTRY_FILTER_BADGE_TAG, useUnmergedTree = true).assertExists()
    }

    @Test
    fun aReturnScrollShowsTheChapterRowThatWasOutsideTheViewport() {
        var scrollTo by mutableStateOf<String?>(null)
        var shown = 0
        val chapters = manyChapters()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntryContent(
                    state = loaded.copy(chapters = chapters),
                    actions = EntryActions(),
                    scrollToChapterPath = scrollTo,
                    onScrollToChapterReady = { shown++ },
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)

        // Without a confirmed return the list stays where it was.
        composeRule.onNodeWithText("Chapter 48").assertIsDisplayed()
        composeRule.onNodeWithText("Chapter 1").assertDoesNotExist()
        assertEquals(0, shown)

        composeRule.runOnUiThread { scrollTo = "/1" }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Chapter 1").assertIsDisplayed()
        assertEquals(1, shown)
    }

    @Test
    fun chapterItemIndexCountsMissingDividersBeforeTheRow() {
        val chapters =
            listOf(
                EntryChapterRow(
                    path = "/3",
                    title = "Chapter 3",
                    isRead = false,
                    position = 0,
                    missingBefore = 2,
                    missingAfter = 1,
                ),
                EntryChapterRow(path = "/2", title = "Chapter 2", isRead = false, position = 0),
            )

        assertEquals(5, chapterItemIndex(chapterPath = "/3", chapters = chapters, startIndex = 4))
        assertEquals(7, chapterItemIndex(chapterPath = "/2", chapters = chapters, startIndex = 4))
    }

    @Test
    fun missingEntryShowsItsMessage() {
        show(EntryUiState(isLoading = false, isMissing = true))

        composeRule.onNodeWithText("This entry is no longer in the library.").assertIsDisplayed()
    }

    @Test
    fun missingEntryKeepsTheBackButton() {
        var backs = 0

        show(
            EntryUiState(isLoading = false, isMissing = true),
            actions = EntryActions(onBack = { backs++ }),
        )

        composeRule.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun entryContentLight() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun entryFilteredHighContrast() {
        show(filtered, contrast = ThemeContrast.HIGH)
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
    @Config(qualifiers = "pt-rBR-w360dp-h800dp-420dpi", fontScale = 1.3f)
    fun entryEmptyPtBrFontScale() {
        show(EntryUiState(isLoading = false, title = "Blue Period", header = EntryHeader(isLocal = true)))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun entryMissing() {
        show(EntryUiState(isLoading = false, isMissing = true))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-450dpi", fontScale = 0.85f)
    fun entryMissingLandscape() {
        show(EntryUiState(isLoading = false, isMissing = true))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun entryLoading() {
        show(EntryUiState())
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun aFirstFetchShowsLoadingAndSearchesNoSuggestions() {
        val events = mutableListOf<EntrySuggestionsEvent>()

        showWaiting(EntryUiState(isLoading = false, isRefreshing = true, title = "Blue Period"), events)
        composeRule.mainClock.advanceTimeBy(1_000L)

        composeRule.onNodeWithText("0 chapters").assertDoesNotExist()
        composeRule.onNodeWithText("No chapters").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Loading…").assertExists()
        assertEquals(emptyList<EntrySuggestionsEvent>(), events)
    }

    @Test
    fun entryFirstFetch() {
        show(firstFetch())
        composeRule.mainClock.advanceTimeBy(1_000L)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun entryFirstFetchDark() {
        show(firstFetch(), darkTheme = true)
        composeRule.mainClock.advanceTimeBy(1_000L)
        composeRule.onRoot().captureRoboImage()
    }

    private fun firstFetch() =
        loaded.copy(isRefreshing = true, isRefreshQuiet = true, chapters = emptyList(), readingTarget = null)

    @Test
    fun aFetchThatEndedWithoutChaptersSaysSoAndSearches() {
        val events = mutableListOf<EntrySuggestionsEvent>()

        showWaiting(EntryUiState(isLoading = false, title = "Blue Period"), events)
        composeRule.mainClock.advanceTimeBy(1_000L)

        composeRule.onNodeWithText("0 chapters").assertExists()
        assertEquals(listOf<EntrySuggestionsEvent>(EntrySuggestionsEvent.Shown("Blue Period")), events.distinct())
    }

    private fun showWaiting(
        state: EntryUiState,
        events: MutableList<EntrySuggestionsEvent>,
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntryContent(state = state, actions = EntryActions(onSuggestionsEvent = { events += it }))
            }
        }
    }

    private fun show(
        state: EntryUiState,
        darkTheme: Boolean = false,
        contrast: ThemeContrast = ThemeContrast.STANDARD,
        actions: EntryActions = EntryActions(),
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false, contrast = contrast) {
                EntryContent(state = state, actions = actions)
            }
        }

        // The screen's entry animations must have ended, or a capture taken early is blank.
        composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
    }

    private companion object {
        const val UNFOLD_FRAMES = 20
        const val SHORT_SCROLL_PIXELS = 30f
        const val TITLE_SCROLL_PIXELS = 400f
        const val SETTLE_MILLIS = 1_000L
        const val FRAMES_TO_SWAP = 4
        const val SCROLLED_INDEX = 20
        const val READ_LABEL = "Continue: chapter 2"
    }
}
