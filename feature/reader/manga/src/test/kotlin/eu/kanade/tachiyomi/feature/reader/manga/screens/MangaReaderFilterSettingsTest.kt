package eu.kanade.tachiyomi.feature.reader.manga.screens

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.manga.overlays.MANGA_READER_BRIGHTNESS_SLIDER_TAG
import eu.kanade.tachiyomi.feature.reader.manga.state.ColorFilterMode
import eu.kanade.tachiyomi.feature.reader.manga.state.ColorSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBackground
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
@Config(qualifiers = "w360dp-h640dp-xhdpi")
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
        composeRule.onNodeWithText("Use custom brightness").performScrollTo().performClick()
        composeRule.onNodeWithText("Screen").performScrollTo().performClick()
        composeRule.onNodeWithText("Grayscale").performScrollTo().performClick()
        composeRule.onNodeWithText("Inverted colors").performScrollTo().performClick()

        val changes = events.filterIsInstance<MangaReaderEvent.ColorSettingChanged>().map { event -> event.change }

        assertTrue(ColorSettingChange.CustomBrightnessEnabled(isEnabled = true) in changes)
        assertTrue(ColorSettingChange.FilterMode(ColorFilterMode.SCREEN) in changes)
        assertTrue(ColorSettingChange.Grayscale(isGrayscale = false) in changes)
        assertTrue(ColorSettingChange.InvertedColors(isInverted = true) in changes)
    }

    @Test
    fun brightnessSliderWaitsForCustomBrightness() {
        show(sheet)

        composeRule.onNodeWithTag(MANGA_READER_BRIGHTNESS_SLIDER_TAG).performScrollTo()
        composeRule.onNodeWithContentDescription("Brightness").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Red").assertIsEnabled()
    }

    @Test
    fun mangaReaderFilterSettingsLight() {
        show(sheet)
        composeRule.onNodeWithText("Inverted colors").performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "+night")
    fun mangaReaderFilterSettingsDark() {
        show(sheet, darkTheme = true)
        composeRule.onNodeWithText("Inverted colors").performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun mangaReaderFilterSettingsFontScale() {
        show(sheet)
        composeRule.onNodeWithText("Inverted colors").performScrollTo()
        captureScreenRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-xhdpi")
    fun mangaReaderFilterSettingsPortuguese() {
        show(sheet)
        composeRule.onNodeWithText("Cores invertidas").performScrollTo()
        captureScreenRoboImage()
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
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                MangaReaderContent(state = state, onEvent = onEvent, onBack = {})
            }
        }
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
