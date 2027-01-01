package eu.kanade.tachiyomi.feature.reader.manga.screens

import android.graphics.Bitmap
import android.view.View
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.FoldArea
import eu.kanade.tachiyomi.core.ui.components.LOADING_DELAY_MILLIS
import eu.kanade.tachiyomi.core.ui.components.LocalFoldArea
import eu.kanade.tachiyomi.feature.reader.manga.components.MANGA_READER_AUTOMATION_TAG
import eu.kanade.tachiyomi.feature.reader.manga.components.MANGA_READER_PAGER_TAG
import eu.kanade.tachiyomi.feature.reader.manga.components.MANGA_READER_PAGE_NUMBER_TAG
import eu.kanade.tachiyomi.feature.reader.manga.components.MANGA_READER_SLIDER_TAG
import eu.kanade.tachiyomi.feature.reader.manga.components.MANGA_READER_STRIP_TAG
import eu.kanade.tachiyomi.feature.reader.manga.components.MANGA_READER_TAP_ZONES_TAG
import eu.kanade.tachiyomi.feature.reader.manga.components.MANGA_READER_VERTICAL_BAR_TAG
import eu.kanade.tachiyomi.feature.reader.manga.state.ImageSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.PageLayout
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBackground
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBottomButton
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.shared.ChapterTransition
import eu.kanade.tachiyomi.feature.reader.shared.READER_ERROR_RETRY_TAG
import eu.kanade.tachiyomi.feature.reader.shared.READER_ERROR_WEBVIEW_TAG
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
@Suppress("LargeClass") // Reader chrome, loading, error and screenshot regressions share the same fixture.
class MangaReaderContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var root: View? = null

    private val loaded =
        MangaReaderUiState(
            isLoading = false,
            title = "Blue Period",
            chapterTitle = "Chapter 3",
            pages = listOf("1", "2", "3"),
            pageImages = mapOf(1 to page(color = 0xFF336699.toInt())),
            currentPage = 1,
            hasPreviousChapter = true,
            hasNextChapter = false,
            previousTransition =
                ChapterTransition(
                    side = TransitionSide.PREVIOUS,
                    fromTitle = "Chapter 3",
                    toTitle = "Chapter 2",
                    missingChapters = 0,
                ),
            nextTransition =
                ChapterTransition(
                    side = TransitionSide.NEXT,
                    fromTitle = "Chapter 3",
                    toTitle = null,
                    missingChapters = 0,
                ),
            isMenuVisible = true,
            settings =
                MangaReaderSettings(
                    background = ReaderBackground.BLACK,
                    bottomButtons = listOf(ReaderBottomButton.READING_MODE, ReaderBottomButton.ROTATION),
                ),
        )

    // A long strip with J2K's default buttons and its vertical bar.
    private val strip =
        loaded.copy(
            pages = List(24) { page -> "${page + 1}" },
            currentPage = 6,
            viewerFlags = ReadingMode.WEBTOON.flagValue,
            settings = MangaReaderSettings(background = ReaderBackground.BLACK),
        )

    private val transition =
        loaded.copy(
            hasNextChapter = true,
            shownTransition = TransitionSide.NEXT,
            isMenuVisible = false,
            settings = MangaReaderSettings(),
            nextTransition =
                ChapterTransition(
                    side = TransitionSide.NEXT,
                    fromTitle = "Chapter 3",
                    toTitle = "Chapter 6",
                    missingChapters = 2,
                ),
        )

    @Test
    fun `the tap zones are named over the pages and hide at the first touch`() {
        val events = mutableListOf<MangaReaderEvent>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MangaReaderContent(
                    state = loaded.copy(isMenuVisible = false, isTapZonesShown = true),
                    onEvent = { event -> events += event },
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("Previous").assertExists()
        composeRule.onNodeWithText("Next").assertExists()
        composeRule.onRoot().performTouchInput { click(center) }

        assertTrue(MangaReaderEvent.TapZonesDismissed in events)
    }

    @Test
    fun chromeShowsTheWorkChapterAndShownPage() {
        var isBackPressed = false

        show(loaded, onBack = { isBackPressed = true })

        composeRule.onNodeWithText("Blue Period").assertExists()
        composeRule.onNodeWithText("Chapter 3").assertExists()
        composeRule.onNodeWithContentDescription("Page 2 of 3").assertExists()
        composeRule.onNodeWithContentDescription("Back").performClick()

        assertTrue(isBackPressed)
    }

    @Test
    fun chapterButtonsSendEventsWhenTheChapterExists() {
        val events = mutableListOf<MangaReaderEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithContentDescription("Previous chapter").performClick()
        composeRule.onNodeWithContentDescription("Next chapter").assertIsNotEnabled()

        assertTrue(MangaReaderEvent.PreviousChapterRequested in events)
    }

    @Test
    fun aTapReportsWhereItLanded() {
        val events = mutableListOf<MangaReaderEvent>()

        show(loaded.copy(isMenuVisible = false), onEvent = { events += it })
        composeRule.onNodeWithTag(MANGA_READER_PAGER_TAG).performTouchInput { click(center) }
        // A single tap waits out the double tap zoom, as in J2K.
        composeRule.mainClock.advanceTimeBy(DOUBLE_TAP_WAIT_MILLIS)

        val tap = events.filterIsInstance<MangaReaderEvent.Tapped>().single()

        assertTrue(abs(tap.x - 0.5f) < 0.05f && abs(tap.y - 0.5f) < 0.05f)
    }

    @Test
    fun aTapOnTheStripReportsWhereItLanded() {
        val events = mutableListOf<MangaReaderEvent>()

        show(
            loaded.copy(isMenuVisible = false, viewerFlags = ReadingMode.WEBTOON.flagValue),
            onEvent = { events += it },
        )
        composeRule.onNodeWithTag(MANGA_READER_STRIP_TAG).performTouchInput { click(center) }
        composeRule.mainClock.advanceTimeBy(DOUBLE_TAP_WAIT_MILLIS)

        val tap = events.filterIsInstance<MangaReaderEvent.Tapped>().single()

        assertTrue(abs(tap.x - 0.5f) < 0.05f && abs(tap.y - 0.5f) < 0.05f)
    }

    @Test
    fun draggingTheSliderLeftGoesForwardInTheRightToLeftPager() {
        val events = mutableListOf<MangaReaderEvent>()
        val sixPages = loaded.copy(pages = List(6) { page -> "${page + 1}" }, currentPage = 2)

        show(sixPages.copy(viewerFlags = ReadingMode.RIGHT_TO_LEFT.flagValue), onEvent = { events += it })
        composeRule.onNodeWithTag(MANGA_READER_SLIDER_TAG).performTouchInput { swipe(start = center, end = centerLeft) }

        assertEquals(MangaReaderEvent.PageSelected(5), events.filterIsInstance<MangaReaderEvent.PageSelected>().last())
    }

    @Test
    fun draggingTheSliderLeftGoesBackInOtherModes() {
        val events = mutableListOf<MangaReaderEvent>()
        val sixPages = loaded.copy(pages = List(6) { page -> "${page + 1}" }, currentPage = 2)

        val noVerticalBar = sixPages.settings.copy(verticalSeekbarModes = emptySet())

        show(
            sixPages.copy(viewerFlags = ReadingMode.WEBTOON.flagValue, settings = noVerticalBar),
            onEvent = { events += it },
        )
        composeRule.onNodeWithTag(MANGA_READER_SLIDER_TAG).performTouchInput { swipe(start = center, end = centerLeft) }

        assertEquals(MangaReaderEvent.PageSelected(0), events.filterIsInstance<MangaReaderEvent.PageSelected>().last())
    }

    @Test
    fun theLongStripUsesJ2ksVerticalBarAndDraggingDownGoesForward() {
        val events = mutableListOf<MangaReaderEvent>()
        val sixPages = loaded.copy(pages = List(6) { page -> "${page + 1}" }, currentPage = 2)

        show(sixPages.copy(viewerFlags = ReadingMode.WEBTOON.flagValue), onEvent = { events += it })
        composeRule.onNodeWithTag(MANGA_READER_VERTICAL_BAR_TAG).assertExists()
        composeRule.onNodeWithTag(MANGA_READER_SLIDER_TAG).performTouchInput {
            swipe(start = center, end = bottomCenter)
        }

        assertEquals(MangaReaderEvent.PageSelected(5), events.filterIsInstance<MangaReaderEvent.PageSelected>().last())
    }

    @Test
    fun thePagersKeepTheHorizontalBar() {
        show(loaded.copy(viewerFlags = ReadingMode.RIGHT_TO_LEFT.flagValue))

        composeRule.onNodeWithTag(MANGA_READER_VERTICAL_BAR_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(MANGA_READER_SLIDER_TAG).assertExists()
    }

    @Test
    fun theCropShortcutCropsThePagedViewer() {
        val events = mutableListOf<MangaReaderEvent>()
        val buttons =
            loaded.settings.copy(
                bottomButtons = listOf(ReaderBottomButton.WEBVIEW, ReaderBottomButton.CROP_BORDERS_PAGED),
            )

        show(
            loaded.copy(viewerFlags = ReadingMode.RIGHT_TO_LEFT.flagValue, settings = buttons),
            onEvent = { events += it },
        )
        // No WebView to open, so its button stays out of the bar.
        composeRule.onNodeWithContentDescription("Open in WebView").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Crop borders").performClick()

        assertTrue(MangaReaderEvent.ImageSettingChanged(ImageSettingChange.BordersCropped(true)) in events)
    }

    @Test
    fun theWebViewIsInTheMenuOnlyWhenTheBarHasNoButtonForIt() {
        var state by mutableStateOf(loaded.copy(settings = loaded.settings.copy(bottomButtons = emptyList())))

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MangaReaderContent(state = state, onEvent = {}, onBack = {}, onOpenInWebView = {})
            }
        }

        composeRule.onNodeWithContentDescription("More").performClick()
        composeRule.onNodeWithText("Open in WebView").assertExists()

        state = state.copy(settings = state.settings.copy(bottomButtons = listOf(ReaderBottomButton.WEBVIEW)))

        composeRule.onNodeWithText("Open in WebView").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Open in WebView").assertExists()
    }

    @Test
    fun hiddenChromeLeavesThePageNumber() {
        show(loaded.copy(isMenuVisible = false))

        composeRule.onNodeWithText("2 / 3").assertExists()
        composeRule.onNodeWithText("Blue Period").assertDoesNotExist()
    }

    @Test
    fun thePageNumberWaitsForTheBottomBarToLeave() {
        var state by mutableStateOf(loaded)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                MangaReaderContent(state = state, onEvent = {}, onBack = {})
            }
        }

        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread {
            state = loaded.copy(isMenuVisible = false)
            Snapshot.sendApplyNotifications()
        }

        repeat(LEAVING_FRAMES) { composeRule.mainClock.advanceTimeByFrame() }

        composeRule.onNodeWithTag(MANGA_READER_PAGE_NUMBER_TAG).assertDoesNotExist()

        composeRule.mainClock.autoAdvance = true

        composeRule.onNodeWithTag(MANGA_READER_PAGE_NUMBER_TAG).assertExists()
    }

    @Test
    fun theReadingModeShortcutPicksAModeForTheSeries() {
        val events = mutableListOf<MangaReaderEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithContentDescription("Reading mode").performClick()
        composeRule.onNodeWithText("Paged (vertical)").performClick()

        assertTrue(MangaReaderEvent.ReadingModeSelected(ReadingMode.VERTICAL) in events)
    }

    @Test
    fun theSettingsSheetPicksTheSeriesModeAndDefault() {
        val events = mutableListOf<MangaReaderEvent>()

        show(loaded.copy(isSettingsSheetVisible = true), onEvent = { events += it })
        composeRule.onNodeWithText("Mode for this series").performClick()
        composeRule.onNodeWithText("Long strip").performClick()

        assertTrue(MangaReaderEvent.ReadingModeSelected(ReadingMode.WEBTOON) in events)
    }

    @Test
    fun aTapOnTheTitleAsksForTheDetails() {
        val events = mutableListOf<MangaReaderEvent>()

        show(loaded.copy(isMenuVisible = true), onEvent = { events += it })
        composeRule.onNodeWithText(loaded.title).performClick()

        assertTrue(MangaReaderEvent.EntryClicked in events)
    }

    @Test
    fun theTransitionPageMarksAChapterAheadThatIsNotDownloaded() {
        show(transition.copy(nextTransition = transition.nextTransition?.copy(isTargetDownloaded = false)))

        composeRule.onNodeWithContentDescription("Not downloaded").assertExists()
    }

    @Test
    fun theTransitionPageWarnsAboutMissingChaptersAndOpensTheNextOne() {
        val events = mutableListOf<MangaReaderEvent>()

        show(transition, onEvent = { events += it })
        composeRule.onNodeWithText("Finished:").assertExists()
        composeRule.onNodeWithText("Chapter 6").assertExists()
        composeRule
            .onNodeWithText("Skipping 2 chapters, either the source is missing them or they have been filtered out")
            .assertExists()
        composeRule.onNodeWithText("Next chapter").performClick()

        assertEquals(
            listOf(MangaReaderEvent.NextChapterRequested),
            events.filterIsInstance<MangaReaderEvent.NextChapterRequested>(),
        )
    }

    @Test
    fun aLongStripShowsItsPages() {
        show(loaded.copy(viewerFlags = ReadingMode.WEBTOON.flagValue))

        composeRule.onNodeWithTag(MANGA_READER_STRIP_TAG).assertExists()
        composeRule.onNodeWithContentDescription("Page 2 of 3").assertExists()
    }

    @Test
    fun errorShowsItsMessageAndTheWayBack() {
        show(MangaReaderUiState(isLoading = false, error = ReaderError.CONTENT_FILE_MISSING))

        composeRule
            .onNodeWithText("Chapter file not found. This reader opens local folders, ZIP, CBZ and EPUB files.")
            .assertExists()
        composeRule.onNodeWithContentDescription("Back").assertExists()
    }

    @Test
    fun errorShowsTheDetailTheSourceAnswered() {
        show(
            MangaReaderUiState(
                isLoading = false,
                error = ReaderError.CONTENT_SOURCE_ERROR,
                errorDetail = "HTTP error 500",
            ),
            onOpenInWebView = {},
        )

        composeRule
            .onNodeWithText("The source could not load this chapter. Try again later, or update the extension.")
            .assertExists()
        composeRule.onNodeWithText("HTTP error 500").assertExists()
        composeRule.onNodeWithTag(READER_ERROR_WEBVIEW_TAG).assertExists()
    }

    @Test
    fun loadingWaitsBeforeShowingItsLabel() {
        composeRule.mainClock.autoAdvance = false
        show(MangaReaderUiState())

        composeRule.mainClock.advanceTimeBy(LOADING_DELAY_MILLIS - 100)
        composeRule.onNodeWithContentDescription("Loading chapter…").assertDoesNotExist()

        composeRule.mainClock.advanceTimeBy(200)
        composeRule.onNodeWithContentDescription("Loading chapter…").assertExists()
    }

    @Test
    fun aFailedChapterHasNoSliderAndItsMessageStaysWhenTheBarsHide() {
        composeRule.setContent {
            val view = LocalView.current

            SideEffect { root = view }

            TachiTheme(darkTheme = false, dynamicColor = false) {
                MangaReaderContent(
                    state = MangaReaderUiState(isLoading = false, error = ReaderError.CONTENT_RATE_LIMITED),
                    onEvent = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithTag(MANGA_READER_SLIDER_TAG).assertDoesNotExist()

        dispatchNavigationBar(isShown = true)
        val shown = composeRule.onNodeWithTag(READER_ERROR_RETRY_TAG).getUnclippedBoundsInRoot().top
        val next = composeRule.onNodeWithContentDescription("Next chapter")
        val controls = next.getUnclippedBoundsInRoot().top

        dispatchNavigationBar(isShown = false)

        assertEquals(shown, composeRule.onNodeWithTag(READER_ERROR_RETRY_TAG).getUnclippedBoundsInRoot().top)
        assertEquals(controls, next.getUnclippedBoundsInRoot().top)
    }

    private fun dispatchNavigationBar(isShown: Boolean) {
        composeRule.runOnUiThread {
            val bar = Insets.of(0, 0, 0, NAVIGATION_BAR_PIXELS)
            val type = WindowInsetsCompat.Type.navigationBars()
            val insets =
                WindowInsetsCompat
                    .Builder()
                    .setInsets(type, if (isShown) bar else Insets.NONE)
                    .setInsetsIgnoringVisibility(type, bar)
                    .setVisible(type, isShown)
                    .build()

            ViewCompat.dispatchApplyWindowInsets(checkNotNull(root), insets)
        }

        composeRule.waitForIdle()
    }

    @Test
    fun errorRetryAsksToLoadTheChapterAgain() {
        val events = mutableListOf<MangaReaderEvent>()

        show(
            MangaReaderUiState(isLoading = false, error = ReaderError.CONTENT_RATE_LIMITED),
            onEvent = { events += it },
        )
        composeRule.onNodeWithText("The site is limiting requests. Wait a moment and try again.").assertExists()
        composeRule.onNodeWithTag(READER_ERROR_RETRY_TAG).assertHeightIsAtLeast(48.dp).performClick()

        assertTrue(MangaReaderEvent.RetryRequested in events)
    }

    @Test
    fun loginErrorOpensTheWebView() {
        var opened = 0

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                MangaReaderContent(
                    state = MangaReaderUiState(isLoading = false, error = ReaderError.CONTENT_LOGIN_REQUIRED),
                    onEvent = {},
                    onBack = {},
                    onOpenInWebView = { opened++ },
                )
            }
        }

        composeRule.onNodeWithTag(READER_ERROR_WEBVIEW_TAG).assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(1, opened)
    }

    // On its side the phone has no height to spare: the seekbar and the shortcuts share one line.
    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi", fontScale = 1f)
    fun mangaReaderLandscape() {
        show(loaded, onOpenInWebView = {})

        val next = composeRule.onNodeWithContentDescription("Next chapter").getUnclippedBoundsInRoot()
        val play = composeRule.onNodeWithTag(MANGA_READER_AUTOMATION_TAG).getUnclippedBoundsInRoot()

        assertTrue("$next $play", play.top < next.bottom && next.top < play.bottom)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun mangaReaderTapZonesBesideVerticalBar() {
        show(strip.copy(isTapZonesShown = true), onOpenInWebView = {})
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w411dp-h891dp-xhdpi", fontScale = 1f)
    fun aZoneBesideTheVerticalBarKeepsItsNameOnOneLine() {
        show(strip.copy(isTapZonesShown = true), onOpenInWebView = {})

        val layouts = mutableListOf<TextLayoutResult>()

        composeRule
            .onAllNodes(hasText("Próxima") and hasAnyAncestor(hasTestTag(MANGA_READER_TAP_ZONES_TAG)))
            .fetchSemanticsNodes()
            .forEach { node ->
                assertEquals(true, node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts))
            }

        assertTrue(layouts.isNotEmpty())
        assertTrue(layouts.all { it.lineCount == 1 && !it.hasVisualOverflow })
    }

    // The page stands beside the cutout, and its number under the middle of the page.
    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi", fontScale = 1f)
    fun thePageNumberIsCentredOnThePageBesideTheCutout() {
        show(loaded.copy(isMenuVisible = false))
        composeRule.runOnUiThread {
            val insets =
                WindowInsetsCompat
                    .Builder()
                    .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(CUTOUT_PIXELS, 0, 0, 0))
                    .build()

            ViewCompat.dispatchApplyWindowInsets(checkNotNull(root), insets)
        }

        composeRule.waitForIdle()

        val number = composeRule.onNodeWithTag(MANGA_READER_PAGE_NUMBER_TAG).getUnclippedBoundsInRoot()

        // 100 px are 50 dp here: the middle of what is left moves by half of it.
        assertEquals(425f, (number.left + number.right).value / 2, 1f)
    }

    @Test
    fun mangaReaderVerticalBarLight() {
        show(strip, onOpenInWebView = {})
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun mangaReaderVerticalBarDark() {
        show(strip.copy(settings = strip.settings.copy(isVerticalSeekbarDockedLeft = true)), darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun mangaReaderVerticalBarFontScale() {
        show(strip, onOpenInWebView = {})
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun mangaReaderVerticalBarPortuguese() {
        show(strip, onOpenInWebView = {})
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun mangaReaderLight() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun mangaReaderDark() {
        show(loaded, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun mangaReaderFontScale() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun mangaReaderPortuguese() {
        show(loaded.copy(viewerFlags = ReadingMode.LEFT_TO_RIGHT.flagValue))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun mangaReaderPageNumber() {
        show(loaded.copy(isMenuVisible = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun mangaReaderTransitionLight() {
        show(transition)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun mangaReaderTransitionDark() {
        show(transition, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun mangaReaderTransitionFontScale() {
        show(transition)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun mangaReaderTransitionPortuguese() {
        show(transition)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun mangaReaderLoading() {
        show(MangaReaderUiState())
        composeRule.mainClock.advanceTimeBy(LOADING_DELAY_MILLIS + 1)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun mangaReaderError() {
        show(MangaReaderUiState(isLoading = false, error = ReaderError.CONTENT_FILE_MISSING))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun mangaReaderErrorDark() {
        show(MangaReaderUiState(isLoading = false, error = ReaderError.CONTENT_FILE_MISSING), darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun mangaReaderErrorFontScale() {
        show(MangaReaderUiState(isLoading = false, error = ReaderError.CONTENT_FILE_MISSING))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun aHingeKeepsTheTwoPagesOfASpreadApart() {
        assertSpreadAroundHinge()
    }

    // A spread's sides are the book's, so a right to left system language does not swap them.
    @Test
    fun aRightToLeftLayoutKeepsTheSpreadsPagesInPlace() {
        assertSpreadAroundHinge(direction = LayoutDirection.Rtl)
    }

    private fun assertSpreadAroundHinge(direction: LayoutDirection = LayoutDirection.Ltr) {
        val spread =
            loaded.copy(
                pages = listOf("1", "2"),
                pageImages = mapOf(0 to page(color = 0xFF336699.toInt()), 1 to page(color = 0xFF996633.toInt())),
                currentPage = 0,
                isDoublePageShifted = true,
                isMenuVisible = false,
                viewerFlags = ReadingMode.LEFT_TO_RIGHT.flagValue,
                settings = loaded.settings.copy(pageLayout = PageLayout.DOUBLE_PAGES),
            )

        // The window is 452 dp wide at 450 dpi: the hinge takes 600 to 660 px of it.
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                CompositionLocalProvider(
                    LocalFoldArea provides FoldArea(left = 600, right = 660),
                    LocalLayoutDirection provides direction,
                ) {
                    MangaReaderContent(state = spread, onEvent = {}, onBack = {})
                }
            }
        }

        val (first, second) =
            listOf("Page 1 of 2", "Page 2 of 2")
                .map { name -> composeRule.onNodeWithContentDescription(name).fetchSemanticsNode().boundsInRoot }

        assertEquals(600f, first.right, 1f)
        assertEquals(660f, second.left, 1f)
    }

    // J2K's pager never mirrors: the reading mode alone says which way a swipe goes.
    @Test
    fun aSwipeToTheLeftGoesForwardInLeftToRightUnderARightToLeftLayout() {
        val shown = swipeRightToLeftLayout(ReadingMode.LEFT_TO_RIGHT) { swipeLeft() }

        assertEquals(listOf(MangaReaderEvent.PageShown(2)), shown)
    }

    @Test
    fun aSwipeToTheRightGoesForwardInRightToLeftUnderARightToLeftLayout() {
        val shown = swipeRightToLeftLayout(ReadingMode.RIGHT_TO_LEFT) { swipeRight() }

        assertEquals(listOf(MangaReaderEvent.PageShown(2)), shown)
    }

    // A tap is read by where it lands on the screen, so its zones are drawn there too.
    @Test
    fun theTapZonesStayInPlaceUnderARightToLeftLayout() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MangaReaderContent(
                        state =
                            loaded.copy(
                                isMenuVisible = false,
                                isTapZonesShown = true,
                                viewerFlags = ReadingMode.LEFT_TO_RIGHT.flagValue,
                            ),
                        onEvent = {},
                        onBack = {},
                    )
                }
            }
        }

        val previous = composeRule.onNodeWithText("Previous").fetchSemanticsNode().boundsInRoot
        val next = composeRule.onNodeWithText("Next").fetchSemanticsNode().boundsInRoot

        assertTrue("$previous $next", previous.left < next.left)
    }

    @Test
    fun aSwipePastTheTransitionOpensTheChapterItNames() {
        val events = mutableListOf<MangaReaderEvent>()

        show(transition.copy(viewerFlags = ReadingMode.LEFT_TO_RIGHT.flagValue), onEvent = { events += it })
        composeRule.onNodeWithTag(MANGA_READER_PAGER_TAG).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertEquals(1, events.count { event -> event == MangaReaderEvent.NextChapterRequested })
    }

    @Test
    fun aShortStripOpensTheNextChapterOnASwipeUpOnly() {
        val events = mutableListOf<MangaReaderEvent>()
        val strip = transition.copy(pages = listOf("1"), viewerFlags = ReadingMode.WEBTOON.flagValue)

        show(strip.copy(pageImages = mapOf(0 to ImageBitmap(width = 200, height = 20))), onEvent = { events += it })
        composeRule.onNodeWithTag(MANGA_READER_STRIP_TAG).performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        assertTrue(MangaReaderEvent.NextChapterRequested !in events)

        composeRule.onNodeWithTag(MANGA_READER_STRIP_TAG).performTouchInput { swipeUp() }
        composeRule.waitForIdle()

        assertTrue(MangaReaderEvent.NextChapterRequested in events)
    }

    private fun swipeRightToLeftLayout(
        mode: ReadingMode,
        gesture: TouchInjectionScope.() -> Unit,
    ): List<MangaReaderEvent.PageShown> {
        val events = mutableListOf<MangaReaderEvent>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MangaReaderContent(
                        state = loaded.copy(viewerFlags = mode.flagValue, isMenuVisible = false),
                        onEvent = { events += it },
                        onBack = {},
                    )
                }
            }
        }

        composeRule.waitForIdle()
        events.clear()
        composeRule.onNodeWithTag(MANGA_READER_PAGER_TAG).performTouchInput(gesture)
        composeRule.waitForIdle()

        return events.filterIsInstance<MangaReaderEvent.PageShown>()
    }

    @Test
    fun theSeriesModeNoticeSitsAboveTheBottomBar() {
        show(loaded.copy(viewerFlags = ReadingMode.WEBTOON.flagValue))

        val notice = composeRule.onNodeWithText("Use default").fetchSemanticsNode().boundsInRoot
        val button = composeRule.onNodeWithContentDescription("Reading mode").fetchSemanticsNode().boundsInRoot

        assertTrue(notice.bottom <= button.top)
    }

    @Test
    fun theSeriesModeNoticeSitsAboveThePageNumber() {
        show(loaded.copy(viewerFlags = ReadingMode.WEBTOON.flagValue, isMenuVisible = false))

        val notice = composeRule.onNodeWithText("Use default").fetchSemanticsNode().boundsInRoot
        val number = composeRule.onNodeWithTag(MANGA_READER_PAGE_NUMBER_TAG).fetchSemanticsNode().boundsInRoot

        assertTrue("$notice $number", notice.bottom <= number.top)
    }

    @Test
    fun theSeriesModeNoticeLeavesTheVerticalBarUncovered() {
        show(strip)

        val action = composeRule.onNodeWithText("Use default").fetchSemanticsNode().boundsInRoot
        val bar = composeRule.onNodeWithTag(MANGA_READER_VERTICAL_BAR_TAG).fetchSemanticsNode().boundsInRoot

        assertTrue("$action $bar", action.right <= bar.left)
    }

    @Test
    fun theSeriesModeNoticeLeavesALeftDockedBarUncovered() {
        show(strip.copy(settings = strip.settings.copy(isVerticalSeekbarDockedLeft = true)))

        val message = composeRule.onNodeWithText("Reading long strip").fetchSemanticsNode().boundsInRoot
        val bar = composeRule.onNodeWithTag(MANGA_READER_VERTICAL_BAR_TAG).fetchSemanticsNode().boundsInRoot

        assertTrue("$message $bar", message.left >= bar.right)
    }

    private fun show(
        state: MangaReaderUiState,
        darkTheme: Boolean = false,
        onEvent: (MangaReaderEvent) -> Unit = {},
        onBack: () -> Unit = {},
        onOpenInWebView: (() -> Unit)? = null,
    ) {
        composeRule.setContent {
            val view = LocalView.current

            SideEffect { root = view }

            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                MangaReaderContent(state = state, onEvent = onEvent, onBack = onBack, onOpenInWebView = onOpenInWebView)
            }
        }
    }

    private fun page(color: Int): ImageBitmap {
        val bitmap = Bitmap.createBitmap(PAGE_WIDTH, PAGE_HEIGHT, Bitmap.Config.ARGB_8888)

        bitmap.eraseColor(color)

        return bitmap.asImageBitmap()
    }

    private companion object {
        const val NAVIGATION_BAR_PIXELS = 135
        const val CUTOUT_PIXELS = 100
        const val LEAVING_FRAMES = 4
        const val PAGE_WIDTH = 120
        const val PAGE_HEIGHT = 180
        const val DOUBLE_TAP_WAIT_MILLIS = 1_000L
    }
}
