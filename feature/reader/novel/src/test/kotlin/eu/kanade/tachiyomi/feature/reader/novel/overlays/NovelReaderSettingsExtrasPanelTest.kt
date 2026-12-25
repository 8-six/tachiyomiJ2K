package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.NOVEL_COLOR_CONFIRM_TAG
import eu.kanade.tachiyomi.core.ui.components.NOVEL_COLOR_FIELD_TAG
import eu.kanade.tachiyomi.core.ui.components.NOVEL_LOW_CONTRAST_TAG
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFontEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFontProblem
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFontsState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelImportedFont
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderTheme
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelSavedTheme
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h2000dp-450dpi", fontScale = 0.85f)
class NovelReaderSettingsExtrasPanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val folder = TemporaryFolder()

    private val events = mutableListOf<NovelReaderEvent>()

    private val changed: List<NovelReaderSettings>
        get() = events.filterIsInstance<NovelReaderEvent.SettingsChanged>().map { it.settings }

    private val sand = NovelSavedTheme(background = 0xFFF4ECD8.toInt(), text = 0)

    @Test
    fun theParagraphSpacingSliderStoresTenths() {
        showText()
        composeRule.onNodeWithText("0.8 em").assertExists()
        composeRule.onNodeWithContentDescription("Paragraph spacing").performScrollTo().performSemanticsAction(
            SemanticsActions.SetProgress,
        ) { setProgress -> check(setProgress(12.2f)) }

        assertEquals(12, changed.last().paragraphSpacingTenths)
    }

    @Test
    fun hyphenationAndBionicReadingChange() {
        showText()
        composeRule.onNodeWithText("Hyphenation").performScrollTo().performClick()
        composeRule.onNodeWithText("Bionic reading").performScrollTo().performClick()

        assertEquals(false, changed[0].isHyphenated)
        assertEquals(true, changed[1].isBionic)
    }

    @Test
    fun theAutoScrollSpeedChanges() {
        show()
        composeRule.onNodeWithContentDescription("Scroll speed").performScrollTo().performSemanticsAction(
            SemanticsActions.SetProgress,
        ) { setProgress -> check(setProgress(7f)) }

        assertEquals(7, changed.last().autoScrollSpeed)
    }

    @Test
    fun theGearClosesTheSheetAndAsksForTheReaderSettings() {
        show()
        composeRule.onNodeWithContentDescription("More reader settings").performClick()

        assertEquals(
            listOf(
                NovelReaderEvent.SettingsSheetVisibilityChanged(isVisible = false),
                NovelReaderEvent.ReaderSettingsClicked,
            ),
            events,
        )
    }

    @Test
    fun fullscreenAndTheSeriesRotationChange() {
        show()
        composeRule.onNodeWithText("Fullscreen").performScrollTo().performClick()
        composeRule.onNodeWithText("Locked portrait").performScrollTo().performClick()

        assertEquals(false, changed[0].isFullscreen)
        assertEquals(ReaderOrientation.LOCKED_PORTRAIT, changed[1].seriesOrientation)
    }

    @Test
    fun anyBackgroundIsPickedAsAHexCode() {
        showText(NovelReaderSettings(theme = NovelReaderTheme.CUSTOM))
        composeRule.onNodeWithTag(NOVEL_READER_PICK_BACKGROUND_TAG).performScrollTo().performClick()
        composeRule.onNodeWithTag(NOVEL_COLOR_FIELD_TAG).performTextReplacement("#102030")
        composeRule.onNodeWithTag(NOVEL_COLOR_CONFIRM_TAG).performClick()

        assertEquals(0xFF102030.toInt(), changed.single().customBackground)
    }

    @Test
    fun aHardToReadTextColorIsKeptWithAWarning() {
        showText(
            NovelReaderSettings(
                theme = NovelReaderTheme.CUSTOM,
                customBackground = 0xFFFFFFFF.toInt(),
                customText = 0xFFEEEEEE.toInt(),
            ),
        )
        composeRule.onNodeWithTag(NOVEL_LOW_CONTRAST_TAG).performScrollTo().assertExists()
        composeRule
            .onNodeWithTag(NOVEL_READER_PICK_TEXT_TAG)
            .performScrollTo()
            .assertIsSelected()
            .performClick()
        composeRule.onNodeWithTag(NOVEL_COLOR_FIELD_TAG).performTextReplacement("#EEEEE0")
        composeRule.onNodeWithTag(NOVEL_COLOR_CONFIRM_TAG).performClick()

        assertEquals(0xFFEEEEE0.toInt(), changed.single().customText)
    }

    @Test
    fun theCustomThemeIsSaved() {
        showText(NovelReaderSettings(theme = NovelReaderTheme.CUSTOM, customBackground = sand.background))
        composeRule.onNodeWithTag(NOVEL_READER_SAVE_THEME_TAG).performScrollTo().performClick()

        assertEquals(listOf(sand), changed.single().savedThemes)
    }

    @Test
    fun aSavedThemeIsApplied() {
        showText(NovelReaderSettings(savedThemes = listOf(sand)))
        composeRule.onNodeWithTag(NOVEL_READER_SAVE_THEME_TAG).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Saved theme #F4ECD8").performScrollTo().performClick()

        assertEquals(NovelReaderTheme.CUSTOM, changed.single().theme)
        assertEquals(sand.background, changed.single().customBackground)
    }

    @Test
    fun theShownSavedThemeCanBeDeleted() {
        showText(
            NovelReaderSettings(
                theme = NovelReaderTheme.CUSTOM,
                customBackground = sand.background,
                savedThemes = listOf(sand),
            ),
        )
        composeRule.onNodeWithTag(NOVEL_READER_DELETE_THEME_TAG).performScrollTo().performClick()

        assertEquals(emptyList<NovelSavedTheme>(), changed.single().savedThemes)
    }

    @Test
    fun anImportedFontIsChosen() {
        val font = importedFont()

        showText(fonts = NovelFontsState(fonts = listOf(font)))
        composeRule.onNodeWithTag(NOVEL_READER_REMOVE_FONT_TAG).assertDoesNotExist()
        composeRule.onNodeWithText("Book Face").performScrollTo().performClick()

        assertEquals("Book_Face.ttf", changed.single().importedFont)
    }

    @Test
    fun theChosenImportedFontIsRemovedAfterConfirming() {
        val font = importedFont()

        showText(NovelReaderSettings(importedFont = font.name), NovelFontsState(fonts = listOf(font)))
        composeRule.onNodeWithTag(NOVEL_READER_REMOVE_FONT_TAG).performScrollTo().performClick()
        composeRule.onNodeWithText("Remove Book Face?").assertExists()
        composeRule.onNodeWithText("Remove").performClick()

        assertEquals(listOf(NovelFontEvent.FontDeleteRequested("Book_Face.ttf")), events)
    }

    @Test
    fun aBundledFontClearsTheImportedOne() {
        val font = importedFont()

        showText(NovelReaderSettings(importedFont = font.name), NovelFontsState(fonts = listOf(font)))
        composeRule.onNodeWithText("Serif").performScrollTo().performClick()

        assertNull(changed.single().importedFont)
    }

    @Test
    fun anImportProblemIsShown() {
        showText(fonts = NovelFontsState(problem = NovelFontProblem.UNSUPPORTED_TYPE))
        composeRule.onNodeWithTag(NOVEL_READER_IMPORT_FONT_TAG).performScrollTo().assertExists()
        composeRule.onNodeWithText("Could not import the font: only .ttf and .otf files work").assertExists()
    }

    // The bundled Nunito file stands in for an imported font, so the chip draws a real typeface.
    private fun importedFont(): NovelImportedFont {
        val file = folder.newFile("Book_Face.ttf")

        File(NUNITO).copyTo(file, overwrite = true)

        return NovelImportedFont(name = file.name, path = file.absolutePath)
    }

    private fun showText(
        settings: NovelReaderSettings = NovelReaderSettings(),
        fonts: NovelFontsState = NovelFontsState(),
    ) {
        show(settings, fonts)
        composeRule.onNodeWithText("Text").performClick()
    }

    private fun show(
        settings: NovelReaderSettings = NovelReaderSettings(),
        fonts: NovelFontsState = NovelFontsState(),
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                Surface {
                    NovelReaderSettingsPanel(
                        settings = settings,
                        fonts = fonts,
                        onEvent = { events += it },
                    )
                }
            }
        }
    }

    private companion object {
        const val NUNITO = "../../../core/designsystem/src/main/res/font/nunito_variable.ttf"
    }
}
