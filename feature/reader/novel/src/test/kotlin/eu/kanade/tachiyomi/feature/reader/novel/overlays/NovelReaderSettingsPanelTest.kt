package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFont
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderTheme
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelSavedTheme
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextAlign
import eu.kanade.tachiyomi.feature.reader.shared.ReaderBrightness
import eu.kanade.tachiyomi.feature.reader.shared.components.READER_BRIGHTNESS_SWITCH_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h2000dp-450dpi", fontScale = 0.85f)
class NovelReaderSettingsPanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<NovelReaderEvent>()

    private val changed: List<NovelReaderSettings>
        get() = events.filterIsInstance<NovelReaderEvent.SettingsChanged>().map { it.settings }

    @Test
    fun aThemeSwatchChangesTheTheme() {
        show()
        composeRule.onNodeWithContentDescription("Theme: Sepia").performClick()

        assertEquals(NovelReaderTheme.SEPIA, changed.single().theme)
    }

    @Test
    fun everyThemeStandsOnThePhoneWithoutScrolling() {
        show()

        listOf("App theme", "Light", "Sepia", "Dark", "Black", "Custom", "E-ink").forEach { name ->
            composeRule
                .onNodeWithContentDescription("Theme: $name")
                .assertIsDisplayed()
                .assertTouchHeightIsEqualTo(48.dp)
        }
    }

    @Test
    fun aReadingModeIsPickedInADialog() {
        show()
        composeRule.onNodeWithText("Animate pages").assertDoesNotExist()
        composeRule.onNodeWithText("Reading mode").performClick()
        composeRule.onNodeWithText("Paged").performClick()

        assertEquals(listOf(NovelReaderEvent.ReadingModeSelected(NovelReadingMode.PAGED)), events)

        composeRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun thePageAnimationSwitchShowsInThePagedMode() {
        show(NovelReaderSettings(seriesReadingMode = NovelReadingMode.PAGED))
        composeRule.onNodeWithText("Animate pages").performScrollTo().performClick()

        assertEquals(false, changed.single().isPageAnimated)
    }

    @Test
    fun fontAndAlignmentChange() {
        show()
        composeRule.onNodeWithText("Font").performClick()
        composeRule.onNodeWithText("Serif").performClick()
        composeRule.onNodeWithText("Alignment").performScrollTo().performClick()
        composeRule.onNodeWithText("Justify").performClick()

        assertEquals(NovelFont.SERIF, changed[0].font)
        assertEquals(NovelTextAlign.JUSTIFY, changed[1].alignment)
    }

    @Test
    fun theTextSizeGrowsByOneAndIsSetFromTheRow() {
        show()
        composeRule.onNodeWithContentDescription("Increase: Text size").performClick()
        composeRule.onNodeWithText("Text size").assert(hasStateDescription("18 sp")).performSemanticsAction(
            SemanticsActions.SetProgress,
        ) { setProgress -> check(setProgress(24.4f)) }

        assertEquals(listOf(19, 24), changed.map { settings -> settings.textSize })
    }

    @Test
    fun theScreenChoicesAreTheMangaReadersOnes() {
        show(NovelReaderSettings(seriesReadingMode = NovelReadingMode.PAGED))
        composeRule.onNodeWithText("Keep screen on").performScrollTo().performClick()
        composeRule.onNodeWithText("Page number").performScrollTo().performClick()
        composeRule.onNodeWithText("Chapter transition").performScrollTo().performClick()
        composeRule.onNodeWithTag(READER_BRIGHTNESS_SWITCH_TAG).performScrollTo().performClick()

        assertEquals(!NovelReaderSettings().isKeepScreenOn, changed[0].isKeepScreenOn)
        assertFalse(changed[1].isPageNumberShown)
        assertFalse(changed[2].isTransitionAlwaysShown)
        assertTrue(changed[3].brightness.isCustom)
    }

    @Test
    fun novelReaderSettingsLight() {
        show(NovelReaderSettings(seriesReadingMode = NovelReadingMode.PAGED))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun novelReaderSettingsDark() {
        show(
            NovelReaderSettings(
                theme = NovelReaderTheme.CUSTOM,
                savedThemes = listOf(NovelSavedTheme(background = 0xFFF4ECD8.toInt(), text = 0)),
                brightness = ReaderBrightness(isCustom = true, value = 40),
            ),
            darkTheme = true,
        )
        openFolds()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w360dp-h2000dp-450dpi", fontScale = 1.3f)
    fun novelReaderSettingsFontScale() {
        show()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h2000dp-450dpi", fontScale = 0.85f)
    fun novelReaderSettingsPortuguese() {
        show(NovelReaderSettings(seriesReadingMode = NovelReadingMode.PAGED))
        composeRule.onRoot().captureRoboImage()
    }

    // No touch, so no ripple is left for a capture to catch.
    private fun openFolds() {
        listOf("Auto-scroll", "Custom theme").forEach { label ->
            composeRule.onNodeWithText(label).performSemanticsAction(SemanticsActions.Expand)
        }
    }

    private fun show(
        settings: NovelReaderSettings = NovelReaderSettings(),
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                Surface {
                    NovelReaderSettingsPanel(
                        settings = settings,
                        onEvent = { events += it },
                    )
                }
            }
        }
    }
}
