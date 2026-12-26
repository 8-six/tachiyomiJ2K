package eu.kanade.tachiyomi.feature.reader.novel.overlays

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlightColor
import eu.kanade.tachiyomi.core.novel.text.NovelTextSearch
import eu.kanade.tachiyomi.feature.reader.novel.components.NovelSearchBar
import eu.kanade.tachiyomi.feature.reader.novel.components.NovelSearchResults
import eu.kanade.tachiyomi.feature.reader.novel.components.NovelSelectionBar
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelHighlightDraft
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelSearchState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextToolsState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTocEntry
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChaptersPanel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h800dp-450dpi", fontScale = 0.85f)
class NovelTextToolsPanelsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<NovelReaderEvent>()
    private val key = WorkKey(sourceId = 7L, path = "/work")
    private val contents =
        listOf(
            NovelTocEntry(chapterPath = "/c1", title = "Chapter 1: The Gate"),
            NovelTocEntry(chapterPath = "/c2", title = "Chapter 2: The Road"),
            NovelTocEntry(chapterPath = "/c3", title = "Chapter 3: The City"),
        )
    private val tools =
        NovelTextToolsState(
            contents = contents,
            highlights =
                listOf(
                    highlight(id = 1L, path = "/c1", text = "The gate opened without a sound.", note = "Foreshadowing"),
                    highlight(id = 2L, path = "/c2", text = "A long road, and longer nights.", color = 2),
                ),
        )

    @Test
    fun aHighlightOpensItsPassageAndItsNoteEditsIt() {
        showHighlights(tools)
        composeRule.onNodeWithText("The gate opened without a sound.").performClick()
        composeRule.onAllNodesWithContentDescription("Edit highlight")[0].performClick()

        assertEquals(
            listOf(NovelReaderToolEvent.HighlightOpened(1L), NovelReaderToolEvent.HighlightTapped(1L)),
            events,
        )
    }

    @Test
    fun theHighlightEditorCopiesItsPassage() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                NovelHighlightEditor(
                    draft = NovelHighlightDraft(passage = "A long road."),
                    onSave = { _, _ -> },
                    onDelete = null,
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription("Copy").performClick()
        composeRule.waitForIdle()

        val context = ApplicationProvider.getApplicationContext<Context>()
        val clip = context.getSystemService(ClipboardManager::class.java).primaryClip

        assertEquals("A long road.", clip?.getItemAt(0)?.text?.toString())
    }

    @Test
    fun highlightsSitUnderTheirChapters() {
        showHighlights(tools)

        composeRule.onNodeWithText("Chapter 1: The Gate").assertExists()
        composeRule.onNodeWithText("Chapter 2: The Road").assertExists()
        composeRule.onNodeWithText("Chapter 3: The City").assertDoesNotExist()
    }

    @Test
    fun theSearchListsEveryMatchAndPicksOne() {
        val text = "The gate opened. Beyond the gate, another gate."

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                NovelSearchResults(
                    search = NovelSearchState(query = "gate", matches = NovelTextSearch(text).find("gate"), index = 0),
                    text = text,
                    onPick = { events += NovelReaderToolEvent.SearchResultPicked(it) },
                )
            }
        }

        composeRule.onNodeWithText("3 matches").assertExists()
        composeRule.onAllNodesWithText(text)[1].performClick()

        assertEquals(listOf<NovelReaderEvent>(NovelReaderToolEvent.SearchResultPicked(1)), events)
    }

    @Test
    fun aContentsRowShowsItsScanlatorAndBookmark() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                ReaderChaptersPanel(
                    chapters =
                        listOf(
                            NovelTocEntry(
                                chapterPath = "/c1",
                                title = "Chapter 1: The Gate",
                                scanlator = "Night Owl",
                                isBookmarked = true,
                            ).toReaderItem(),
                        ),
                    currentPath = "/c1",
                    onPick = {},
                    onBookmark = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText("Night Owl", substring = true).assertExists()
        composeRule.onNodeWithContentDescription("Remove bookmark").assertExists()
    }

    @Test
    fun exportWaitsForAHighlight() {
        showHighlights(NovelTextToolsState())
        composeRule.onNodeWithText("Export as Markdown").assertDoesNotExist()
        composeRule.onNodeWithText("No highlights yet").assertExists()
        composeRule.onNodeWithText("Long press the text to highlight it or add a note.").assertExists()
    }

    @Test
    fun aContentsEntryOpensItsChapter() {
        showContents()
        composeRule.onNodeWithText("Chapter 3: The City").performClick()

        assertEquals(listOf(NovelReaderToolEvent.ContentsEntrySelected("/c3")), events)
    }

    @Test
    fun searchButtonsMoveBetweenMatches() {
        show { NovelSearchBar(search = search(), text = "", onEvent = { events += it }) }
        composeRule.onNodeWithText("2/3").assertExists()
        composeRule.onNodeWithContentDescription("Next match").performClick()
        composeRule.onNodeWithContentDescription("Previous match").performClick()
        composeRule.onNodeWithContentDescription("Close search").performClick()

        assertEquals(
            listOf(
                NovelReaderToolEvent.SearchNext,
                NovelReaderToolEvent.SearchPrevious,
                NovelReaderToolEvent.SearchVisibilityChanged(isOpen = false),
            ),
            events,
        )
    }

    @Test
    fun aSearchWithoutMatchesHasNoButtonsToMoveBetweenThem() {
        show { NovelSearchBar(search = NovelSearchState(isOpen = true, query = "zzz"), text = "", onEvent = {}) }
        composeRule.onNodeWithContentDescription("Next match").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Previous match").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Close search").assertExists()
    }

    @Test
    fun theSelectionBarHighlightsInTheChosenColor() {
        val colors = mutableListOf<NovelHighlightColor>()

        show { SelectionBar(onHighlight = { colors += it }) }
        composeRule.onNodeWithContentDescription("Blue highlight").performClick()

        assertEquals(listOf(NovelHighlightColor.BLUE), colors)
    }

    @Test
    fun novelHighlightsLight() {
        showHighlights(tools)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun novelHighlightsDark() {
        showHighlights(tools, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h800dp-450dpi", fontScale = 1.3f)
    fun novelHighlightsFontScale() {
        showHighlights(tools)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h800dp-450dpi", fontScale = 0.85f)
    fun novelHighlightsPortuguese() {
        showHighlights(tools)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun novelHighlightsEmptyLight() {
        showHighlights(NovelTextToolsState())
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h800dp-450dpi", fontScale = 1.3f)
    fun novelHighlightsEmptyFontScale() {
        showHighlights(NovelTextToolsState())
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi", fontScale = 1f)
    fun novelHighlightsEmptyLandscape() {
        showHighlights(NovelTextToolsState())
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun novelContentsLight() {
        showContents()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun novelTextBarsDark() {
        showBars(darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h800dp-450dpi", fontScale = 1.3f)
    fun novelTextBarsPortugueseFontScale() {
        showBars()
        composeRule.onRoot().captureRoboImage()
    }

    private fun showHighlights(
        state: NovelTextToolsState,
        darkTheme: Boolean = false,
    ) {
        show(darkTheme) { NovelHighlightsPanel(tools = state, onEvent = { events += it }, onExport = {}) }
    }

    private fun showContents() {
        show {
            ReaderChaptersPanel(
                chapters = contents.map { entry -> entry.toReaderItem() },
                currentPath = "/c2",
                onPick = { path -> events += NovelReaderToolEvent.ContentsEntrySelected(path) },
                onBookmark = { _, _ -> },
            )
        }
    }

    private fun showBars(darkTheme: Boolean = false) {
        show(darkTheme) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                NovelSearchBar(search = search(), text = "", onEvent = {})
                SelectionBar(onHighlight = {})
            }
        }
    }

    private fun show(
        darkTheme: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) { Surface { content() } }
        }
    }

    private fun search() =
        NovelSearchState(
            isOpen = true,
            query = "road",
            chapterPath = "/c2",
            matches = listOf(2, 10, 20).map { start -> NovelTextSearch.Match(start = start, end = start + 4) },
            index = 1,
        )

    private fun highlight(
        id: Long,
        path: String,
        text: String,
        color: Int = 0,
        note: String? = null,
    ) = HighlightRecord(
        id = id,
        workKey = key,
        chapterPath = path,
        start = 0,
        end = text.length,
        text = text,
        color = color,
        note = note,
    )
}

@Composable
private fun SelectionBar(onHighlight: (NovelHighlightColor) -> Unit) {
    NovelSelectionBar(onCopy = {}, onHighlight = onHighlight, onNote = {}, onDismiss = {})
}
