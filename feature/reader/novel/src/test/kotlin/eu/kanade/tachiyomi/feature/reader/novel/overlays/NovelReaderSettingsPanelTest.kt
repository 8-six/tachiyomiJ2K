package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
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
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextAlign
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
        showText()
        composeRule.onNodeWithContentDescription("Sepia").performClick()

        assertEquals(NovelReaderTheme.SEPIA, changed.single().theme)
    }

    @Test
    fun everyThemeSwatchHasItsNameUnderIt() {
        showText()

        listOf("App theme", "Light", "Sepia", "Dark", "Black", "Custom", "E-ink").forEach { name ->
            val label = composeRule.onNodeWithText(name).fetchSemanticsNode().boundsInRoot
            val swatch = composeRule.onNodeWithContentDescription(name).fetchSemanticsNode().boundsInRoot

            assertTrue(name, label.top >= swatch.bottom)
        }
    }

    @Test
    fun theFontAndThemeButtonsAreAsCompactAsTheOtherChips() {
        showText(NovelReaderSettings(theme = NovelReaderTheme.CUSTOM))

        listOf(
            composeRule.onNodeWithText("Justify"),
            composeRule.onNodeWithText("Serif"),
            composeRule.onNodeWithTag(NOVEL_READER_IMPORT_FONT_TAG),
            composeRule.onNodeWithTag(NOVEL_READER_SAVE_THEME_TAG),
        ).forEach { button -> button.assertHeightIsEqualTo(32.dp).assertTouchHeightIsEqualTo(48.dp) }
    }

    @Test
    fun theSheetIsTitledAndItsWrappedChipRowsDoNotTouch() {
        show()
        composeRule.onNodeWithText("Reader settings").assertExists()

        val rows =
            composeRule
                .onAllNodes(hasAnyAncestor(hasTestTag(NOVEL_READER_ROTATION_TAG)) and isSelectable())
                .fetchSemanticsNodes()
                .map { node -> node.boundsInRoot }
                .groupBy { bounds -> bounds.top }
                .toSortedMap()
                .values
                .toList()

        assertTrue("$rows", rows.size > 1)
        assertTrue("$rows", rows[1].first().top > rows[0].first().bottom)
    }

    @Test
    fun theCustomThemeShowsItsColors() {
        showText(NovelReaderSettings(theme = NovelReaderTheme.CUSTOM))
        composeRule.onNodeWithText("Automatic").assertExists()
        composeRule.onAllNodesWithContentDescription("Color 2")[0].performScrollTo().performClick()

        assertEquals(NovelReaderTheme.CUSTOM, changed.single().theme)
        assertTrue(changed.single().customBackground != NovelReaderSettings.DEFAULT_CUSTOM_BACKGROUND)
    }

    @Test
    fun aReadingModeChipSelectsTheSeriesMode() {
        show()
        composeRule.onNodeWithText("Animate page transitions").assertDoesNotExist()
        composeRule.onNodeWithText("Paged").performClick()

        assertEquals(listOf(NovelReaderEvent.ReadingModeSelected(NovelReadingMode.PAGED)), events)
    }

    @Test
    fun thePageAnimationSwitchShowsInThePagedMode() {
        show(NovelReaderSettings(seriesReadingMode = NovelReadingMode.PAGED))
        composeRule.onNodeWithText("Animate page transitions").performClick()

        assertEquals(false, changed.single().isPageAnimated)
    }

    @Test
    fun fontAndAlignmentChange() {
        showText()
        composeRule.onNodeWithText("Serif").performScrollTo().performClick()
        composeRule.onNodeWithText("Justify").performScrollTo().performClick()

        assertEquals(NovelFont.SERIF, changed[0].font)
        assertEquals(NovelTextAlign.JUSTIFY, changed[1].alignment)
    }

    @Test
    fun theTextSizeSliderStoresWholeSizes() {
        showText()
        composeRule.onNodeWithText("18 sp").assertExists()
        composeRule.onNodeWithContentDescription("Text size").performScrollTo().performSemanticsAction(
            SemanticsActions.SetProgress,
        ) { setProgress -> check(setProgress(24.4f)) }

        assertEquals(24, changed.last().textSize)
    }

    @Test
    fun novelReaderSettingsLight() {
        show(NovelReaderSettings(seriesReadingMode = NovelReadingMode.PAGED))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun novelReaderSettingsDark() {
        showText(NovelReaderSettings(theme = NovelReaderTheme.CUSTOM), darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h2000dp-450dpi", fontScale = 1.3f)
    fun novelReaderSettingsFontScale() {
        showText()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h2000dp-450dpi", fontScale = 0.85f)
    fun novelReaderSettingsPortuguese() {
        show(NovelReaderSettings(seriesReadingMode = NovelReadingMode.PAGED))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun theDisplayChoicesAreTheMangaReadersOnes() {
        show(NovelReaderSettings(seriesReadingMode = NovelReadingMode.PAGED))
        composeRule.onNodeWithText("Keep screen on").performScrollTo().performClick()
        composeRule.onNodeWithText("Show page number").performScrollTo().performClick()
        composeRule.onNodeWithText("Always show chapter transition").performScrollTo().performClick()
        composeRule.onNodeWithText("Use custom brightness").performScrollTo().performClick()

        assertEquals(!NovelReaderSettings().isKeepScreenOn, changed[0].isKeepScreenOn)
        assertFalse(changed[1].isPageNumberShown)
        assertFalse(changed[2].isTransitionAlwaysShown)
        assertTrue(changed[3].brightness.isCustom)
    }

    private fun showText(
        settings: NovelReaderSettings = NovelReaderSettings(),
        darkTheme: Boolean = false,
    ) {
        show(settings, darkTheme)
        // No touch, so no ripple is left for a capture to catch.
        composeRule.onNodeWithText("Text").performSemanticsAction(SemanticsActions.OnClick)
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
