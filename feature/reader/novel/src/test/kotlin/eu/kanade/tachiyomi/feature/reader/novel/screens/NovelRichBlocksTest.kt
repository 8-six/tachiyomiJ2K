package eu.kanade.tachiyomi.feature.reader.novel.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.novel.document.LinkTarget
import eu.kanade.tachiyomi.core.novel.document.ResourceKey
import eu.kanade.tachiyomi.core.novel.text.NovelChapterParser
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_IMAGE_TAG
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_TABLE_TAG
import eu.kanade.tachiyomi.feature.reader.novel.overlays.NOVEL_IMAGE_VIEWER_TAG
import eu.kanade.tachiyomi.feature.reader.novel.overlays.NovelImageViewerContent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderTheme
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.imageSizes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalCoilApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class NovelRichBlocksTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val html =
        "<h2>The Map Room</h2>" +
            "<p>The archivist unrolled the chart on the table and pointed at the river.</p>" +
            "<p><img src='https://example.org/map.png' width='600' height='300' alt='River map'></p>" +
            "<table><tr><th>Town</th><th>Days</th><th>Note</th></tr>" +
            "<tr><td><a href='#n'>Westford</a></td><td>3</td><td>By the old road</td></tr>" +
            "<tr><td>Harrow</td><td>5</td><td>Ferry in summer</td></tr></table>" +
            "<p>They set out at dawn.</p>" +
            "<p id='n' role='doc-footnote'>A market town.</p>"
    private val sources = mutableMapOf<ResourceKey, String>()
    private val document =
        NovelChapterParser.parse(html = html, registerResource = { key, uri -> sources[key] = uri })
    private val chapter =
        NovelChapterText(
            path = "/c1",
            title = "Chapter 1",
            text = document.text,
            document = document,
            imageSources = sources.toMap(),
            imageSizes = imageSizes(document = document, sources = sources),
        )
    private val state =
        NovelReaderUiState(
            isLoading = false,
            title = "Book",
            chapters = listOf(chapter),
            currentChapterPath = "/c1",
            hasNextChapter = true,
        )

    @Test
    fun theTableIsDrawnAsAGridWithItsCells() {
        show(state)

        composeRule
            .onNodeWithTag(NOVEL_TABLE_TAG)
            .assertHeightIsAtLeast(60.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Text, listOf(AnnotatedString(tableText()))))
    }

    @Test
    fun aChapterLaidOutInATableIsReadAsText() {
        val long = NovelChapterParser.parse("<table><tr><td>${"word ".repeat(30_000)}</td><td>x</td></tr></table>")

        show(state.copy(chapters = listOf(chapter.copy(text = long.text, document = long))))

        composeRule.onNodeWithTag(NOVEL_TABLE_TAG).assertDoesNotExist()
    }

    @Test
    fun aGridTallerThanALayoutCanHoldIsStillShown() {
        val columns = "<td>${"w ".repeat(1_500)}</td>".repeat(6)
        val tall = NovelChapterParser.parse("<table>${"<tr>$columns</tr>"}</table>")

        show(state.copy(chapters = listOf(chapter.copy(text = tall.text, document = tall))))

        composeRule.onNodeWithTag(NOVEL_TABLE_TAG).assertExists()
    }

    @Test
    fun aLinkInATableCellIsFollowed() {
        val events = mutableListOf<NovelReaderEvent>()

        show(state, onEvent = { events += it })
        composeRule.onNodeWithTag(NOVEL_TABLE_TAG).performTouchInput {
            // Inside the padding of the first column, on the second row's first letters.
            click(Offset(x = 10.dp.toPx(), y = height * 0.5f))
        }

        assertEquals(
            listOf(NovelReaderToolEvent.LinkTapped(chapterPath = "/c1", target = LinkTarget.Anchor("n"))),
            events.filterIsInstance<NovelReaderToolEvent.LinkTapped>(),
        )
        assertTrue(NovelReaderEvent.MenuToggled !in events)
    }

    @Test
    fun aLongPressInATableCellSelectsItsWord() {
        val events = mutableListOf<NovelReaderEvent>()

        show(state, onEvent = { events += it })
        composeRule.onNodeWithTag(NOVEL_TABLE_TAG).performTouchInput {
            longClick(Offset(x = 10.dp.toPx(), y = height * 0.85f))
        }

        val started = events.filterIsInstance<NovelReaderToolEvent.SelectionStarted>().single()

        assertEquals("Harrow", wordAt(started.offset))
    }

    @Test
    fun tappingTheIllustrationOpensIt() {
        val events = mutableListOf<NovelReaderEvent>()

        show(state, onEvent = { events += it })
        composeRule.onNodeWithTag(NOVEL_IMAGE_TAG).assertHeightIsAtLeast(100.dp).performClick()

        assertEquals(
            listOf(NovelReaderToolEvent.ImageTapped(source = "https://example.org/map.png", description = "River map")),
            events.filterIsInstance<NovelReaderToolEvent.ImageTapped>(),
        )
    }

    @Test
    fun theViewerZoomsOnADoubleTapAndCloses() {
        var closed = 0

        composeRule.setContent {
            WithImages {
                TachiTheme(darkTheme = true, dynamicColor = false) {
                    NovelImageViewerContent(source = "map", description = "River map", onDismiss = { closed++ })
                }
            }
        }

        val image = composeRule.onNodeWithContentDescription("River map")

        image.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Zoom 100%"))
        image.performTouchInput { doubleClick(center) }
        image.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Zoom 250%"))
        composeRule.onNodeWithTag(NOVEL_IMAGE_VIEWER_TAG).assertExists()
        composeRule
            .onNodeWithContentDescription("Close")
            .assertTouchWidthIsEqualTo(48.dp)
            .assertTouchHeightIsEqualTo(48.dp)
            .performClick()

        assertEquals(1, closed)
    }

    @Test
    fun novelRichBlocksLight() {
        show(state)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun novelRichBlocksDark() {
        show(state.copy(settings = state.settings.copy(theme = NovelReaderTheme.DARK)), darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun novelRichBlocksFontScale() {
        show(state)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun novelRichBlocksPortuguese() {
        show(state.copy(isMenuVisible = true))
        composeRule.onRoot().captureRoboImage()
    }

    private fun tableText(): String =
        document.text
            .substring(startIndex = document.text.indexOf("Town"), endIndex = document.text.indexOf("summer") + 6)

    private fun wordAt(offset: Int): String {
        val text = document.text
        var start = offset
        var end = offset

        while (start > 0 && text[start - 1].isLetter()) start--
        while (end < text.length && text[end].isLetter()) end++

        return text.substring(startIndex = start, endIndex = end)
    }

    private fun show(
        state: NovelReaderUiState,
        darkTheme: Boolean = false,
        onEvent: (NovelReaderEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            WithImages {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                    NovelReaderContent(state = state, onEvent = onEvent, onBack = {})
                }
            }
        }
    }

    // Coil cannot fetch in tests; the preview handler draws a small map for every illustration instead.
    @Composable
    private fun WithImages(content: @Composable () -> Unit) {
        CompositionLocalProvider(
            LocalInspectionMode provides true,
            LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { map },
            content = content,
        )
    }

    private companion object {
        val map = drawnMap().asImage()

        private fun drawnMap(): Bitmap {
            val bitmap = Bitmap.createBitmap(120, 60, Bitmap.Config.ARGB_8888)
            val ink =
                Paint().apply {
                    color = 0xFF3A6EA5.toInt()
                    strokeWidth = 6f
                }

            bitmap.eraseColor(0xFFE8DCC0.toInt())
            Canvas(bitmap).drawLine(0f, 40f, 120f, 20f, ink)

            return bitmap
        }
    }
}
