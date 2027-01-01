package eu.kanade.tachiyomi.feature.reader.novel.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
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
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_READER_PAGER_TAG
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_RULE_TAG
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_TABLE_TAG
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.novel.state.imageSizes
import eu.kanade.tachiyomi.feature.reader.novel.state.imagesByOffset
import eu.kanade.tachiyomi.feature.reader.novel.state.reduce
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// The split table fixture is sized for this page; a larger one holds the whole table.
@OptIn(ExperimentalCoilApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class NovelPagedRichBlocksTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sources = mutableMapOf<ResourceKey, String>()

    private val imageHtml =
        "<p>The archivist unrolled the chart on the table.</p>" +
            "<p><img src='https://example.org/map.png' width='600' height='300' alt='River map'></p>" +
            "<p>They set out at dawn.</p>"

    private val tableHtml =
        "<p>Fares across the river.</p>" +
            "<table><tr><th>Town</th><th>Days</th><th>Note</th></tr>" +
            "<tr><td>Westford</td><td>3</td><td>By the old road</td></tr>" +
            "<tr><td>Harrow</td><td>5</td><td>Ferry in summer</td></tr></table>" +
            "<p>They set out at dawn.</p>"

    private val imageChapter = chapter(html = imageHtml)

    private val tableChapter = chapter(html = tableHtml)

    private val ruleChapter = chapter(html = "<p>The road ends at the gate.</p><hr><p>Morning came late.</p>")

    private val splitTableHtml =
        "<p>Rows below.</p><table>" +
            (0..29).joinToString(separator = "") { index ->
                val label = rowLabel(index)

                "<tr><td>$label</td><td>$label</td><td>$label</td></tr>"
            } +
            "</table><p>After the table.</p>"
    private val splitTableChapter = chapter(html = splitTableHtml)
    private val lastLabel = rowLabel(29)

    private val lateImageHtml =
        (1..25).joinToString(separator = "") { index ->
            "<p>Paragraph $index. The archivist kept walking along the river road toward the distant hills.</p>"
        } + "<p><img src='https://example.org/map.png' width='600' height='300' alt='River map'></p>" +
            "<p>They set out at dawn.</p>"
    private val lateImageChapter = chapter(html = lateImageHtml)

    private val linkedTableHtml =
        "<p>Fares across the river.</p>" +
            "<table><tr><th>Town</th><th>Days</th><th>Note</th></tr>" +
            "<tr><td><a href='#n'>Westford</a></td><td>3</td><td>By the old road</td></tr>" +
            "<tr><td>Harrow</td><td>5</td><td>Ferry in summer</td></tr></table>" +
            "<p>They set out at dawn.</p>"
    private val linkedTableChapter = chapter(html = linkedTableHtml)

    private val longText =
        (1..40).joinToString(separator = "\n\n") { index ->
            "Paragraph $index. The rain kept falling on the old road while the travellers talked about the city."
        }
    private val longChapter = NovelChapterText(path = "/c1", title = "Chapter 1", text = longText)

    @Test
    fun tappingAPagedIllustrationOpensIt() {
        val events = mutableListOf<NovelReaderEvent>()

        show(imageState(), onEvent = { events += it })
        composeRule.onNodeWithTag(NOVEL_IMAGE_TAG).assertHeightIsAtLeast(100.dp).performTouchInput { click() }

        assertTrue(
            NovelReaderToolEvent.ImageTapped(source = "https://example.org/map.png", description = "River map") in
                events,
        )
    }

    @Test
    fun thePagedTableIsDrawnAsAGridWithItsCells() {
        show(tableState())

        composeRule
            .onNodeWithTag(NOVEL_TABLE_TAG)
            .assertHeightIsAtLeast(60.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Text, listOf(AnnotatedString(tableText()))))
    }

    @Test
    fun aTableSplitAcrossPagesShowsOnlyItsOwnRowsOnEachPage() {
        show(splitTableState(offset = 0L))
        composeRule.waitForIdle()

        val firstPage = tableTokens()

        assertTrue(rowLabel(0) in firstPage)
        assertTrue(lastLabel !in firstPage)
    }

    @Test
    fun aTableAtTheStartOfTheChapterPaginatesAndShowsItsRows() {
        val tableOnly = chapter(html = tableOnlyHtml())
        val offset = tableOnly.text.indexOf(lastLabel).toLong()

        show(paged(loaded(tableOnly)).copy(offset = offset))
        composeRule.waitForIdle()

        assertTrue(lastLabel in tableTokens())
    }

    @Test
    fun aTableAtTheStartOfTheChapterShowsInTheScrollMode() {
        show(loaded(chapter(html = tableOnlyHtml())))
        composeRule.waitForIdle()

        assertTrue(rowLabel(0) in tableTokens())
    }

    @Test
    fun theRowsOfASplitTableOnTheSecondPageAreHitTestableAndAnnounced() {
        val events = mutableListOf<NovelReaderEvent>()
        val offset = splitTableChapter.text.indexOf(lastLabel).toLong()

        show(splitTableState(offset = offset), onEvent = { events += it })
        composeRule.waitForIdle()

        val secondPage = tableTokens()

        assertTrue(lastLabel in secondPage)
        assertTrue(rowLabel(0) !in secondPage)

        composeRule.onNodeWithTag(NOVEL_TABLE_TAG).performTouchInput { longClick(center) }
        composeRule.waitForIdle()

        val started = events.filterIsInstance<NovelReaderToolEvent.SelectionStarted>().single()
        val word = wordIn(text = splitTableChapter.text, offset = started.offset)

        assertTrue(word in secondPage)
        assertTrue(word != rowLabel(0))
    }

    @Test
    fun longPressingAPagedTableCellStartsASingleSelectionAtItsWord() {
        val events = mutableListOf<NovelReaderEvent>()

        show(tableState(), onEvent = { events += it })
        composeRule.onNodeWithTag(NOVEL_TABLE_TAG).performTouchInput {
            longClick(Offset(x = 10.dp.toPx(), y = height * 0.85f))
        }

        composeRule.waitForIdle()

        val started = events.filterIsInstance<NovelReaderToolEvent.SelectionStarted>().single()

        assertEquals("Harrow", wordIn(text = tableChapter.text, offset = started.offset))
    }

    @Test
    fun tappingALinkInAPagedTableFollowsIt() {
        val events = mutableListOf<NovelReaderEvent>()

        show(paged(loaded(linkedTableChapter)), onEvent = { events += it })
        composeRule.onNodeWithTag(NOVEL_TABLE_TAG).performTouchInput {
            click(Offset(x = 10.dp.toPx(), y = height * 0.5f))
        }

        composeRule.waitForIdle()

        assertEquals(
            listOf(NovelReaderToolEvent.LinkTapped(chapterPath = "/c1", target = LinkTarget.Anchor("n"))),
            events.filterIsInstance<NovelReaderToolEvent.LinkTapped>(),
        )
        assertTrue(NovelReaderEvent.MenuToggled !in events)
    }

    @Test
    fun anIllustrationOnALaterPageOfAMultiPageChapterIsShownAndOpens() {
        val events = mutableListOf<NovelReaderEvent>()
        val document = lateImageChapter.document ?: error("No illustration")
        val imageOffset = document.imagesByOffset().keys.single()
        val state = paged(loaded(lateImageChapter)).copy(offset = imageOffset.toLong())

        show(state, onEvent = { events += it })
        composeRule.waitForIdle()

        val shown = events.filterIsInstance<NovelReaderEvent.OffsetShown>()

        assertTrue(shown.isNotEmpty() && shown.all { event -> event.offset > 0L })
        composeRule.onNodeWithTag(NOVEL_IMAGE_TAG).assertHeightIsAtLeast(100.dp).performTouchInput { click() }

        assertTrue(
            NovelReaderToolEvent.ImageTapped(source = "https://example.org/map.png", description = "River map") in
                events,
        )
    }

    @Test
    fun anEmptyPagedChapterShowsNoPage() {
        val events = mutableListOf<NovelReaderEvent>()
        val empty = NovelChapterText(path = "/c1", title = "Empty", text = "")

        show(paged(loaded(empty)), onEvent = { events += it })
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(NOVEL_READER_PAGER_TAG).assertExists()
        assertEquals(emptyList<NovelReaderEvent.OffsetShown>(), events.filterIsInstance<NovelReaderEvent.OffsetShown>())
    }

    @Test
    fun aNewPageHeightKeepsTheShownOffset() {
        val events = mutableListOf<NovelReaderEvent>()
        val initial = paged(loaded(longChapter))
        var state by mutableStateOf(initial.copy(settings = initial.settings.copy(isPageAnimated = false)))
        var height by mutableStateOf(640.dp)

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                Box(modifier = Modifier.size(width = 360.dp, height = height)) {
                    NovelReaderContent(
                        state = state,
                        onEvent = { event ->
                            events += event
                            state = state.reduce(event)
                        },
                        onBack = {},
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(NOVEL_READER_PAGER_TAG).performTouchInput { click(centerRight) }
        composeRule.waitForIdle()
        composeRule.waitUntil(5_000) { state.offset > 0L }

        val offset = state.offset
        val beforeLength = shownPageTexts().maxOf { text -> text.length }
        val snippet = longText.substring(startIndex = offset.toInt(), endIndex = offset.toInt() + 10)

        composeRule.runOnIdle { height = 420.dp }
        composeRule.waitUntil(5_000) { shownPageTexts().any { text -> snippet in text } }

        val afterTexts = shownPageTexts()
        val afterLength = afterTexts.maxOf { text -> text.length }

        assertTrue(state.offset in 1..offset)
        assertTrue(afterTexts.any { text -> snippet in text })
        assertTrue(afterLength < beforeLength)
    }

    @Test
    fun aSceneBreakIsALineInBothModes() {
        var state by mutableStateOf(loaded(ruleChapter))

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                NovelReaderContent(state = state, onEvent = {}, onBack = {})
            }
        }

        composeRule.onNodeWithTag(NOVEL_RULE_TAG).assertExists()
        composeRule.onRoot().captureRoboImage()

        state = paged(state)
        composeRule.onNodeWithTag(NOVEL_RULE_TAG).assertExists()
    }

    @Test
    fun novelPagedImageLight() {
        show(imageState())
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun novelPagedTableLight() {
        show(tableState())
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun novelPagedSplitTablePageOneLight() {
        show(splitTableState(offset = 0L))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun novelPagedSplitTablePageTwoLight() {
        show(splitTableState(offset = splitTableChapter.text.indexOf(lastLabel).toLong()))
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage()
    }

    private fun tableOnlyHtml(): String =
        "<table>" +
            (0..29).joinToString(separator = "") { index ->
                val label = rowLabel(index)

                "<tr><td>$label</td><td>$label</td><td>$label</td></tr>"
            } +
            "</table>"

    private fun chapter(html: String): NovelChapterText {
        val document =
            NovelChapterParser.parse(html = html, registerResource = { key, uri -> sources[key] = uri })

        return NovelChapterText(
            path = "/c1",
            title = "Chapter 1",
            text = document.text,
            document = document,
            imageSources = sources.toMap(),
            imageSizes = imageSizes(document = document, sources = sources),
        )
    }

    private fun imageState(): NovelReaderUiState = paged(loaded(imageChapter))

    private fun tableState(): NovelReaderUiState = paged(loaded(tableChapter))

    private fun splitTableState(offset: Long): NovelReaderUiState =
        paged(loaded(splitTableChapter)).copy(offset = offset)

    private fun tableTokens(): List<String> =
        composeRule
            .onNodeWithTag(NOVEL_TABLE_TAG)
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .joinToString(separator = "") { annotated -> annotated.text }
            .split('\t', '\n')
            .filter { token -> token.isNotBlank() }

    private fun shownPageTexts(): List<String> =
        composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
            .fetchSemanticsNodes()
            .flatMap { node ->
                val config = node.config

                if (config.contains(SemanticsProperties.Text)) {
                    config[SemanticsProperties.Text].map { annotated -> annotated.text }
                } else {
                    emptyList()
                }
            }

    private fun wordIn(
        text: String,
        offset: Int,
    ): String {
        var start = offset
        var end = offset

        while (start > 0 && text[start - 1].isLetter()) start--
        while (end < text.length && text[end].isLetter()) end++

        return text.substring(startIndex = start, endIndex = end)
    }

    private fun loaded(chapter: NovelChapterText): NovelReaderUiState =
        NovelReaderUiState(
            isLoading = false,
            title = "Book",
            chapters = listOf(chapter),
            currentChapterPath = chapter.path,
            hasNextChapter = true,
        )

    private fun paged(state: NovelReaderUiState): NovelReaderUiState =
        state.copy(settings = state.settings.copy(seriesReadingMode = NovelReadingMode.PAGED))

    private fun tableText(): String {
        val text = tableChapter.text

        return text.substring(
            startIndex = text.indexOf("Town"),
            endIndex = text.indexOf("summer") + "summer".length,
        )
    }

    private fun show(
        state: NovelReaderUiState,
        onEvent: (NovelReaderEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            WithImages {
                TachiTheme(darkTheme = false, dynamicColor = false) {
                    NovelReaderContent(state = state, onEvent = onEvent, onBack = {})
                }
            }
        }
    }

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

        fun rowLabel(index: Int): String = "${'A' + index / 26}${'A' + index % 26}"

        fun drawnMap(): Bitmap {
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
