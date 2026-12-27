package eu.kanade.tachiyomi.feature.reader.manga.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.manga.overlays.MANGA_READER_LUT_FILE_TAG
import eu.kanade.tachiyomi.feature.reader.manga.overlays.MANGA_READER_LUT_PROBLEM_TAG
import eu.kanade.tachiyomi.feature.reader.manga.state.ColorFilterMode
import eu.kanade.tachiyomi.feature.reader.manga.state.ColorPreset
import eu.kanade.tachiyomi.feature.reader.manga.state.ColorSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBackground
import eu.kanade.tachiyomi.feature.reader.shared.components.READER_BRIGHTNESS_SWITCH_TAG
import eu.kanade.tachiyomi.feature.reader.shared.lut.CubeLutProblem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class MangaReaderFilterSettingsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sheet =
        MangaReaderUiState(
            isLoading = false,
            title = "Blue Period",
            chapterTitle = "Chapter 3",
            pages = listOf("1", "2", "3"),
            isSettingsSheetVisible = true,
            settings =
                MangaReaderSettings(
                    isColorFilterEnabled = true,
                    colorFilterValue = 0x80FF8000.toInt(),
                    colorFilterMode = ColorFilterMode.MULTIPLY,
                    isGrayscale = true,
                ),
        )

    private val lutSheet =
        sheet.copy(
            settings =
                MangaReaderSettings(
                    colorPreset = ColorPreset.SEPIA,
                    contrast = 20,
                    sharpen = 40,
                    isLutEnabled = true,
                    lutName = "film.cube",
                ),
            lutProblem = CubeLutProblem.BAD_ENTRY,
        )

    private val filteredPage =
        MangaReaderUiState(
            isLoading = false,
            title = "Blue Period",
            chapterTitle = "Chapter 3",
            pages = listOf("1"),
            pageImages = mapOf(0 to page()),
            settings =
                MangaReaderSettings(
                    background = ReaderBackground.WHITE,
                    isCustomBrightness = true,
                    customBrightness = -30,
                    isColorFilterEnabled = true,
                    colorFilterValue = 0x60FF8000,
                    isColorInverted = true,
                ),
        )

    @Test
    fun filterSwitchesAndBlendModeSendColorSettings() {
        val events = mutableListOf<MangaReaderEvent>()

        show(sheet, onEvent = { events += it })
        composeRule.onNodeWithTag(READER_BRIGHTNESS_SWITCH_TAG).performScrollTo().performClick()
        composeRule.onNodeWithText("Blend mode").performScrollTo().performClick()
        composeRule.onNode(hasText("Screen") and isSelectable()).performClick()
        composeRule.onNodeWithText("Grayscale").performScrollTo().performClick()
        composeRule.onNodeWithText("Inverted colors").performScrollTo().performClick()

        val changes = events.filterIsInstance<MangaReaderEvent.ColorSettingChanged>().map { event -> event.change }

        assertTrue(ColorSettingChange.CustomBrightnessEnabled(isEnabled = true) in changes)
        assertTrue(ColorSettingChange.FilterMode(ColorFilterMode.SCREEN) in changes)
        assertTrue(ColorSettingChange.Grayscale(isGrayscale = false) in changes)
        assertTrue(ColorSettingChange.InvertedColors(isInverted = true) in changes)
    }

    @Test
    fun presetAndLutSwitchSendColorSettings() {
        val events = mutableListOf<MangaReaderEvent>()

        show(lutSheet, onEvent = { events += it })
        composeRule.onNodeWithText("Color preset").performScrollTo().performClick()
        composeRule.onNodeWithText("Dark pages, same colors").performClick()
        composeRule.onNodeWithText("Color LUT: film.cube").performScrollTo().performClick()

        val changes = events.filterIsInstance<MangaReaderEvent.ColorSettingChanged>().map { event -> event.change }

        assertTrue(ColorSettingChange.Preset(ColorPreset.DARK_PAGES) in changes)
        assertTrue(ColorSettingChange.LutEnabled(isEnabled = false) in changes)
    }

    @Test
    fun contrastAndSharpeningSayTheirValuesAndMove() {
        val events = mutableListOf<MangaReaderEvent>()

        show(lutSheet, onEvent = { events += it })
        composeRule.onNodeWithText("Contrast").performScrollTo().assert(hasStateDescription("20"))
        composeRule.onNodeWithContentDescription("Decrease: Contrast").performClick()
        composeRule.onNodeWithText("Sharpen (GPU)").performScrollTo().assert(hasStateDescription("40"))
        composeRule.onNodeWithContentDescription("Increase: Sharpen (GPU)").performClick()

        assertEquals(
            listOf(ColorSettingChange.Contrast(19), ColorSettingChange.Sharpen(45)),
            events.filterIsInstance<MangaReaderEvent.ColorSettingChanged>().map { event -> event.change },
        )
    }

    @Test
    fun theFoldSaysWhatChangesTheColors() {
        show(lutSheet, isFoldOpen = false)

        composeRule
            .onNodeWithText("Sepia · Contrast 20 · Sharpen (GPU) 40 · film.cube")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun theChannelsShowWhileTheReadersOwnFilterIsOn() {
        show(sheet.copy(settings = MangaReaderSettings()))

        composeRule.onNodeWithText("Custom filter").performScrollTo()
        composeRule.onNodeWithContentDescription("Red").assertDoesNotExist()
    }

    @Test
    fun noLutSwitchUntilAFileIsChosen() {
        show(sheet)

        composeRule.onNodeWithTag(MANGA_READER_LUT_FILE_TAG).performScrollTo()
        composeRule.onNodeWithText("No file chosen").assertIsDisplayed()
        composeRule.onNodeWithText("Color LUT:", substring = true).assertDoesNotExist()
    }

    @Test
    fun lutFileRowOpensTheSystemPicker() {
        show(sheet)

        composeRule.onNodeWithTag(MANGA_READER_LUT_FILE_TAG).performScrollTo().performClick()

        val started = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity

        assertEquals(Intent.ACTION_OPEN_DOCUMENT, started?.action)
    }

    @Test
    fun aRejectedLutSaysWhy() {
        show(lutSheet)

        composeRule
            .onNodeWithText("Not a usable .cube LUT: a table line is not three numbers")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun mangaReaderLutSettingsLight() {
        show(lutSheet)
        composeRule.onNodeWithTag(MANGA_READER_LUT_PROBLEM_TAG).performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun mangaReaderLutSettingsDark() {
        show(lutSheet, darkTheme = true)
        composeRule.onNodeWithTag(MANGA_READER_LUT_PROBLEM_TAG).performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun mangaReaderLutSettingsFontScale() {
        show(lutSheet)
        composeRule.onNodeWithTag(MANGA_READER_LUT_PROBLEM_TAG).performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun mangaReaderLutSettingsPortuguese() {
        show(lutSheet)
        composeRule.onNodeWithTag(MANGA_READER_LUT_PROBLEM_TAG).performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    fun mangaReaderPresetSettingsLight() {
        show(lutSheet)
        composeRule.onNodeWithText("Contrast").performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    fun brightnessSliderWaitsForCustomBrightness() {
        show(sheet)

        composeRule.onNodeWithContentDescription("Brightness").assertIsNotEnabled()
        composeRule.onNodeWithTag(READER_BRIGHTNESS_SWITCH_TAG).assertIsOff()
        composeRule.onNodeWithContentDescription("Red").performScrollTo().assertIsEnabled()
    }

    @Test
    fun mangaReaderFilterSettingsLight() {
        show(sheet)
        composeRule.onNodeWithText("Inverted colors").performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun mangaReaderFilterSettingsDark() {
        show(sheet, darkTheme = true)
        composeRule.onNodeWithText("Inverted colors").performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun mangaReaderFilterSettingsFontScale() {
        show(sheet)
        composeRule.onNodeWithText("Inverted colors").performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun mangaReaderFilterSettingsPortuguese() {
        show(sheet)
        composeRule.onNodeWithText("Cores invertidas").performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    fun mangaReaderPresetPage() {
        show(
            filteredPage.copy(
                settings =
                    MangaReaderSettings(
                        background = ReaderBackground.WHITE,
                        colorPreset = ColorPreset.SEPIA,
                        contrast = 30,
                    ),
            ),
        )
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun mangaReaderFilteredPage() {
        show(filteredPage)
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: MangaReaderUiState,
        darkTheme: Boolean = false,
        onEvent: (MangaReaderEvent) -> Unit = {},
        isFoldOpen: Boolean = true,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                MangaReaderContent(state = state, onEvent = onEvent, onBack = {})
            }
        }

        if (state.isSettingsSheetVisible && isFoldOpen) openFold()
    }

    // A touch would leave a fading ripple in the screenshot.
    private fun openFold() {
        composeRule
            .onNode(hasText("Color and filters") or hasText("Cor e filtros"))
            .performSemanticsAction(SemanticsActions.Expand)
    }

    private fun page(): ImageBitmap {
        val bitmap = Bitmap.createBitmap(PAGE_WIDTH, PAGE_HEIGHT, Bitmap.Config.ARGB_8888)

        bitmap.eraseColor(PAGE_COLOR)

        // A dark band shows what the inversion and filter do to both ends of the range.
        for (y in 0 until PAGE_HEIGHT / 3) {
            for (x in 0 until PAGE_WIDTH) bitmap.setPixel(x, y, BAND_COLOR)
        }

        return bitmap.asImageBitmap()
    }

    private companion object {
        const val PAGE_WIDTH = 120
        const val PAGE_HEIGHT = 180
        const val PAGE_COLOR = 0xFF3366CC.toInt()
        const val BAND_COLOR = 0xFF111111.toInt()
    }
}
