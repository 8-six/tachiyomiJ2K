package eu.kanade.tachiyomi.feature.reader.manga.screens

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.IntSize
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.manga.state.AutomationSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.DisplaySettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.ImageSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.PageLayout
import eu.kanade.tachiyomi.feature.reader.manga.state.PageScale
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBackground
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.shared.components.READER_SETTINGS_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class MangaReaderImageSettingsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sheet =
        MangaReaderUiState(
            isLoading = false,
            title = "Blue Period",
            chapterTitle = "Chapter 3",
            pages = listOf("1", "2", "3"),
            isSettingsSheetVisible = true,
            settings = MangaReaderSettings(pageLayout = PageLayout.DOUBLE_PAGES, isBorderCropped = true),
        )

    private val webtoonSheet =
        sheet.copy(viewerFlags = ReadingMode.WEBTOON.flagValue, settings = sheet.settings.copy(webtoonPageGap = 8))

    private val spread =
        MangaReaderUiState(
            isLoading = false,
            title = "Blue Period",
            chapterTitle = "Chapter 3",
            pages = listOf("1", "2", "3"),
            pageImages = mapOf(1 to page(color = 0xFF336699.toInt()), 2 to page(color = 0xFF996633.toInt())),
            currentPage = 1,
            settings =
                MangaReaderSettings(
                    defaultReadingMode = ReadingMode.RIGHT_TO_LEFT.flagValue,
                    pageLayout = PageLayout.DOUBLE_PAGES,
                    background = ReaderBackground.BLACK,
                ),
        )

    @Test
    fun sheetSendsScreenAndViewerDisplaySettings() {
        val events = mutableListOf<MangaReaderEvent>()

        show(sheet, onEvent = { events += it })
        composeRule.onNodeWithText("Page number").performScrollTo().performClick()
        composeRule.onNodeWithText("Chapter transition").performScrollTo().performClick()
        composeRule.onNodeWithText("Background color").performScrollTo().performClick()
        composeRule.onNodeWithText("Gray").performClick()
        composeRule.onNodeWithText("Navigate to pan").performScrollTo().performClick()

        val sent = events.filterIsInstance<MangaReaderEvent.DisplaySettingChanged>().map { it.change }

        assertEquals(
            listOf(
                DisplaySettingChange.PageNumber(isShown = false),
                DisplaySettingChange.TransitionAlwaysShown(isShown = false),
                DisplaySettingChange.Background(ReaderBackground.GRAY),
                DisplaySettingChange.PanNavigation(isPanned = false),
            ),
            sent,
        )
    }

    @Test
    fun theVerticalBarIsPickedForManyModesInOneDialog() {
        val events = mutableListOf<MangaReaderEvent>()

        show(sheet, onEvent = { events += it })
        openFolds("Vertical bar")
        composeRule.onNodeWithText("Use in").performScrollTo().performClick()
        composeRule.onNode(hasText("Paged (vertical)") and isToggleable()).performClick()
        composeRule.onNode(hasText("Paged (left to right)") and isToggleable()).performClick()
        composeRule.onNodeWithText("OK").performClick()
        composeRule.onNodeWithContentDescription("Decrease: Height").performScrollTo().performClick()

        val settings = sheet.settings

        assertEquals(
            listOf(
                DisplaySettingChange.SeekbarMode(
                    mode = ReadingMode.VERTICAL,
                    isVertical = ReadingMode.VERTICAL !in settings.verticalSeekbarModes,
                ),
                DisplaySettingChange.SeekbarMode(
                    mode = ReadingMode.LEFT_TO_RIGHT,
                    isVertical = ReadingMode.LEFT_TO_RIGHT !in settings.verticalSeekbarModes,
                ),
                DisplaySettingChange.SeekbarHeight(settings.verticalSeekbarHeightPercent - 5),
            ),
            events.filterIsInstance<MangaReaderEvent.DisplaySettingChanged>().map { it.change },
        )
    }

    @Test
    fun theAutomationMovesByTheStepsOfJ2K() {
        val events = mutableListOf<MangaReaderEvent>()
        val flashing =
            MangaReaderSettings(isFlashOnPageChange = true, automationDuration = 10, flashDurationMillis = 100)

        show(sheet.copy(settings = flashing), onEvent = { events += it })
        openFolds("Automation and flash")
        composeRule.onNodeWithContentDescription("Increase: Time per page").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Increase: Stop after").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Increase: Duration").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Decrease: Duration").assertIsNotEnabled()

        assertEquals(
            listOf(
                AutomationSettingChange.FlipInterval(flashing.autoFlipInterval + 1),
                AutomationSettingChange.Duration(15),
                AutomationSettingChange.FlashDuration(200),
            ),
            events.filterIsInstance<MangaReaderEvent.AutomationSettingChanged>().map { it.change },
        )
    }

    @Test
    fun theLastRowClosesTheSheetAndAsksForTheReaderSettings() {
        val events = mutableListOf<MangaReaderEvent>()

        show(sheet, onEvent = { events += it })
        events.clear()
        composeRule.onNodeWithText("All settings").performScrollTo().performClick()

        assertEquals(
            listOf(
                MangaReaderEvent.SettingsSheetVisibilityChanged(isVisible = false),
                MangaReaderEvent.ReaderSettingsClicked,
            ),
            events,
        )
    }

    @Test
    fun sheetSwitchesAndChoicesSendImageSettings() {
        val events = mutableListOf<MangaReaderEvent>()

        show(sheet, onEvent = { events += it })
        composeRule.onNodeWithText("Split wide pages").performScrollTo().performClick()
        composeRule.onNodeWithText("Crop borders").performScrollTo().performClick()
        composeRule.onNodeWithText("Scale type").performScrollTo().performClick()
        composeRule.onNodeWithText("Fit width").performClick()

        val changes = events.filterIsInstance<MangaReaderEvent.ImageSettingChanged>().map { event -> event.change }

        assertTrue(ImageSettingChange.WidePagesSplit(isSplit = true) in changes)
        assertTrue(ImageSettingChange.BordersCropped(isCropped = false) in changes)
        assertTrue(ImageSettingChange.Scale(PageScale.FIT_WIDTH) in changes)
    }

    @Test
    fun aLongStripShowsItsOwnImageSettings() {
        val events = mutableListOf<MangaReaderEvent>()
        val webtoon = sheet.copy(viewerFlags = ReadingMode.WEBTOON.flagValue)

        show(webtoon, onEvent = { events += it })
        composeRule.onNodeWithText("Scale type").assertDoesNotExist()
        composeRule.onNodeWithText("Split wide pages").performScrollTo().performClick()
        composeRule.onNodeWithText("Crop borders").performScrollTo().performClick()
        composeRule.onNodeWithText("Zoom out").performScrollTo().performClick()
        composeRule.onNodeWithText("Disable pinch to zoom").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Increase: Side padding").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Increase: Page gap").performScrollTo().performClick()

        val changes = events.filterIsInstance<MangaReaderEvent.ImageSettingChanged>().map { event -> event.change }

        assertTrue(ImageSettingChange.WebtoonSplit(isSplit = true) in changes)
        assertTrue(ImageSettingChange.WebtoonBordersCropped(isCropped = true) in changes)
        assertTrue(ImageSettingChange.WebtoonZoomOut(isEnabled = true) in changes)
        assertTrue(ImageSettingChange.WebtoonPinchZoomDisabled(isDisabled = true) in changes)
        assertTrue(ImageSettingChange.SidePadding(percent = 5) in changes)
        assertTrue(ImageSettingChange.PageGap(dp = 4) in changes)
    }

    @Test
    fun theGappedStripUsesThePagedCropSwitch() {
        val events = mutableListOf<MangaReaderEvent>()

        show(sheet.copy(viewerFlags = ReadingMode.CONTINUOUS_VERTICAL.flagValue), onEvent = { events += it })
        composeRule.onNodeWithText("Crop borders").performScrollTo().performClick()

        val changes = events.filterIsInstance<MangaReaderEvent.ImageSettingChanged>().map { event -> event.change }

        assertTrue(ImageSettingChange.BordersCropped(isCropped = false) in changes)
    }

    @Test
    fun mangaReaderWebtoonImageSettingsLight() {
        show(webtoonSheet)
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun mangaReaderWebtoonImageSettingsDark() {
        show(webtoonSheet, darkTheme = true)
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun mangaReaderWebtoonImageSettingsFontScale() {
        show(webtoonSheet)
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun mangaReaderWebtoonImageSettingsPortuguese() {
        show(webtoonSheet)
        captureScreenRoboImage()
    }

    @Test
    fun aSpreadShowsBothPages() {
        show(spread)

        composeRule.onNodeWithContentDescription("Page 2 of 3").assertExists()
        composeRule.onNodeWithContentDescription("Page 3 of 3").assertExists()
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi", fontScale = 1f)
    fun mangaReaderSettingsLandscape() {
        show(sheet)
        captureScreenRoboImage()
    }

    @Test
    fun aSheetOpenByHalfSurvivesTurningThePhone() {
        var starts = 0
        val restoration = StateRestorationTester(composeRule)

        restoration.setContent {
            val isTurned = remember { ++starts > 1 }
            val upright = LocalWindowInfo.current
            val window =
                object : WindowInfo by upright {
                    override val containerSize =
                        upright.containerSize.run { if (isTurned) IntSize(width = height, height = width) else this }
                }

            CompositionLocalProvider(LocalWindowInfo provides window) {
                TachiTheme(dynamicColor = false) { MangaReaderContent(state = sheet, onEvent = {}, onBack = {}) }
            }
        }

        composeRule.onNodeWithTag(READER_SETTINGS_TAG).assertIsDisplayed()

        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithTag(READER_SETTINGS_TAG).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h2600dp-450dpi", fontScale = 0.85f)
    fun mangaReaderEverySettingPortuguese() {
        show(webtoonSheet.copy(settings = webtoonSheet.settings.copy(isFlashOnPageChange = true)))
        openFolds("Automação e piscar", "Barra vertical", "Cor e filtros")
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun mangaReaderCustomFilterDark() {
        val filtered = sheet.settings.copy(isColorFilterEnabled = true, colorFilterValue = 0x80FF8000.toInt())

        show(sheet.copy(settings = filtered), darkTheme = true)
        openFolds("Color and filters")
        composeRule.onNodeWithText("Blend mode").performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    fun mangaReaderModeDialog() {
        show(webtoonSheet)
        composeRule.onNodeWithText("Mode for this series").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNode(hasText("Paged (vertical)")).assertIsDisplayed()
        captureScreenRoboImage()
    }

    @Test
    fun mangaReaderImageSettingsLight() {
        show(sheet)
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun mangaReaderImageSettingsDark() {
        show(sheet, darkTheme = true)
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun mangaReaderImageSettingsFontScale() {
        show(sheet)
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun mangaReaderImageSettingsPortuguese() {
        show(sheet)
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-xhdpi", fontScale = 0.85f)
    fun mangaReaderDoublePageSpread() {
        show(spread)
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: MangaReaderUiState,
        darkTheme: Boolean = false,
        onEvent: (MangaReaderEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                MangaReaderContent(state = state, onEvent = onEvent, onBack = {})
            }
        }
    }

    // A touch would leave a fading ripple in the screenshot.
    private fun openFolds(vararg labels: String) {
        for (label in labels) {
            composeRule.onNodeWithText(label).performSemanticsAction(SemanticsActions.Expand)
        }
    }

    private fun page(color: Int): ImageBitmap {
        val bitmap = Bitmap.createBitmap(PAGE_WIDTH, PAGE_HEIGHT, Bitmap.Config.ARGB_8888)

        bitmap.eraseColor(color)

        return bitmap.asImageBitmap()
    }

    private companion object {
        const val PAGE_WIDTH = 120
        const val PAGE_HEIGHT = 180
    }
}
