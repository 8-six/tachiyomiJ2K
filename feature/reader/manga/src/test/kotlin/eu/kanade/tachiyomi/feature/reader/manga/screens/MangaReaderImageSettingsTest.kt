package eu.kanade.tachiyomi.feature.reader.manga.screens

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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
import eu.kanade.tachiyomi.feature.reader.manga.state.DisplaySettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.ImageSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.PageLayout
import eu.kanade.tachiyomi.feature.reader.manga.state.PageScale
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBackground
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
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
    fun sheetSendsGeneralAndViewerDisplaySettings() {
        val events = mutableListOf<MangaReaderEvent>()

        show(sheet, onEvent = { events += it }, tab = GENERAL_TAB)
        composeRule.onNodeWithText("Show page number").performScrollTo().performClick()
        composeRule.onNodeWithText("Always show chapter transition").performScrollTo().performClick()
        composeRule.onNodeWithText("Gray").performScrollTo().performClick()
        openTab(VIEWER_TAB)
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
    fun sheetSwitchesAndChoicesSendImageSettings() {
        val events = mutableListOf<MangaReaderEvent>()

        show(sheet, onEvent = { events += it })
        composeRule.onNodeWithText("Split wide pages").performScrollTo().performClick()
        composeRule.onNodeWithText("Crop borders").performScrollTo().performClick()
        composeRule.onNodeWithText("Fit width").performScrollTo().performClick()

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
        composeRule.onNodeWithText("Fit screen").assertDoesNotExist()
        composeRule.onNodeWithText("Split wide pages").performScrollTo().performClick()
        composeRule.onNodeWithText("Crop borders").performScrollTo().performClick()
        composeRule.onNodeWithText("Enable zoom out").performScrollTo().performClick()
        composeRule.onNodeWithText("Disable pinch to zoom").performScrollTo().performClick()
        composeRule.onNodeWithText("Side padding").performScrollTo()
        // The two slider values; the colour preset's "None" option is a radio row.
        composeRule.onAllNodes(hasText("None") and !isSelectable()).assertCountEquals(2)

        val changes = events.filterIsInstance<MangaReaderEvent.ImageSettingChanged>().map { event -> event.change }

        assertTrue(ImageSettingChange.WebtoonSplit(isSplit = true) in changes)
        assertTrue(ImageSettingChange.WebtoonBordersCropped(isCropped = true) in changes)
        assertTrue(ImageSettingChange.WebtoonZoomOut(isEnabled = true) in changes)
        assertTrue(ImageSettingChange.WebtoonPinchZoomDisabled(isDisabled = true) in changes)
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
        composeRule.onNodeWithText("8 dp").performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun mangaReaderWebtoonImageSettingsDark() {
        show(webtoonSheet, darkTheme = true)
        composeRule.onNodeWithText("8 dp").performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun mangaReaderWebtoonImageSettingsFontScale() {
        show(webtoonSheet)
        composeRule.onNodeWithText("8 dp").performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun mangaReaderWebtoonImageSettingsPortuguese() {
        show(webtoonSheet)
        composeRule.onNodeWithText("8 dp").performScrollTo()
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

        composeRule.onNodeWithText("Reader settings").assertIsDisplayed()

        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText("Reader settings").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun mangaReaderGeneralSettingsPortuguese() {
        show(sheet, tab = GENERAL_TAB)
        captureScreenRoboImage()
    }

    @Test
    fun mangaReaderImageSettingsLight() {
        show(sheet)
        composeRule.onNodeWithText("Fit screen").performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun mangaReaderImageSettingsDark() {
        show(sheet, darkTheme = true)
        composeRule.onNodeWithText("Fit screen").performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun mangaReaderImageSettingsFontScale() {
        show(sheet)
        composeRule.onNodeWithText("Fit screen").performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun mangaReaderImageSettingsPortuguese() {
        show(sheet)
        composeRule.onNodeWithText("Ajustar à tela").performScrollTo()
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
        tab: Int = VIEWER_TAB,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                MangaReaderContent(state = state, onEvent = onEvent, onBack = {})
            }
        }

        if (state.isSettingsSheetVisible) openTab(tab)
    }

    // The sheet opens on its General tab. A touch would leave a fading ripple in the screenshot.
    private fun openTab(tab: Int) {
        composeRule
            .onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))[tab]
            .performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun page(color: Int): ImageBitmap {
        val bitmap = Bitmap.createBitmap(PAGE_WIDTH, PAGE_HEIGHT, Bitmap.Config.ARGB_8888)

        bitmap.eraseColor(color)

        return bitmap.asImageBitmap()
    }

    private companion object {
        const val GENERAL_TAB = 0
        const val VIEWER_TAB = 1
        const val PAGE_WIDTH = 120
        const val PAGE_HEIGHT = 180
    }
}
