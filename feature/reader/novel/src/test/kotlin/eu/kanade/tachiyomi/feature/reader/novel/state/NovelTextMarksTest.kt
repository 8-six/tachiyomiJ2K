package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.novel.text.NovelTextSearch
import eu.kanade.tachiyomi.feature.reader.novel.components.highlightAt
import eu.kanade.tachiyomi.feature.reader.novel.components.textToolTap
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class NovelTextMarksTest {
    private val key = WorkKey(sourceId = 1L, path = "/work")
    private val text = "a".repeat(100)
    private val chapter = NovelChapterText(path = "/c1", title = "One", text = text)

    private val outer = highlight(id = 3L, start = 10, end = 60, color = 0)
    private val inner = highlight(id = 1L, start = 20, end = 30, color = 2)
    private val older = highlight(id = 4L, start = 70, end = 80, color = 1)
    private val newer = highlight(id = 5L, start = 70, end = 80, color = 3)

    private fun highlight(
        id: Long,
        start: Int,
        end: Int,
        color: Int,
        path: String = "/c1",
    ) = HighlightRecord(
        id = id,
        workKey = key,
        chapterPath = path,
        start = start,
        end = end,
        text = text.substring(startIndex = start, endIndex = end),
        color = color,
        dateCreated = id,
    )

    @Test
    fun `overlapping highlights layer the shorter one and the newer one on top`() {
        val layers = listOf(inner, newer, outer, older).inLayerOrder()

        assertEquals(listOf(outer, inner, older, newer), layers)
    }

    @Test
    fun `a tap edits the top layer, so a highlight inside another stays reachable`() {
        val highlights = listOf(inner, outer, older, newer)

        assertEquals(inner, highlights.topmostAt(25))
        assertEquals(outer, highlights.topmostAt(15))
        assertEquals(outer, highlights.topmostAt(30))
        assertEquals(newer, highlights.topmostAt(75))
        assertNull(highlights.topmostAt(60))
    }

    @Test
    fun `marks draw highlights in layers, then matches, then the selection, inside the text`() {
        val tools =
            NovelTextToolsState(
                highlights = listOf(inner, outer, highlight(id = 9L, start = 0, end = 5, color = 1, path = "/c2")),
                selection = NovelTextSelection(chapterPath = "/c1", start = 25, end = 120),
                search =
                    NovelSearchState(
                        chapterPath = "/c1",
                        matches =
                            listOf(
                                NovelTextSearch.Match(start = 2, end = 4),
                                NovelTextSearch.Match(start = 40, end = 42),
                            ),
                        index = 1,
                    ),
            )

        assertEquals(
            listOf(
                NovelTextMark(start = 10, end = 60, kind = NovelMarkKind.HIGHLIGHT, colorIndex = 0),
                NovelTextMark(start = 20, end = 30, kind = NovelMarkKind.HIGHLIGHT, colorIndex = 2),
                NovelTextMark(start = 2, end = 4, kind = NovelMarkKind.MATCH),
                NovelTextMark(start = 40, end = 42, kind = NovelMarkKind.CURRENT_MATCH),
                NovelTextMark(start = 25, end = 100, kind = NovelMarkKind.SELECTION),
            ),
            tools.marksOf(chapterPath = "/c1", document = null, length = text.length),
        )
        assertEquals(
            emptyList<NovelTextMark>(),
            NovelTextToolsState().marksOf(chapterPath = "/c1", document = null, length = 10),
        )
    }

    @Test
    fun `a highlight across a page break paints its part on each page`() {
        val marks =
            listOf(
                NovelTextMark(start = 40, end = 70, kind = NovelMarkKind.HIGHLIGHT),
                NovelTextMark(start = 10, end = 20, kind = NovelMarkKind.SELECTION),
                NovelTextMark(start = 60, end = 65, kind = NovelMarkKind.MATCH),
            )

        assertEquals(
            listOf(
                NovelTextMark(start = 40, end = 50, kind = NovelMarkKind.HIGHLIGHT),
                NovelTextMark(start = 10, end = 20, kind = NovelMarkKind.SELECTION),
            ),
            marks.clippedTo(start = 0, end = 50),
        )
        assertEquals(
            listOf(
                NovelTextMark(start = 50, end = 70, kind = NovelMarkKind.HIGHLIGHT),
                NovelTextMark(start = 60, end = 65, kind = NovelMarkKind.MATCH),
            ),
            marks.clippedTo(start = 50, end = 100),
        )
        // A mark that ends where the page starts paints nothing there.
        assertEquals(emptyList<NovelTextMark>(), marks.take(2).clippedTo(start = 70, end = 100))
    }

    @Test
    fun `a mark inside the page is kept as it is`() {
        val mark = NovelTextMark(start = 10, end = 20, kind = NovelMarkKind.SELECTION)

        assertSame(mark, listOf(mark).clippedTo(start = 0, end = 50).single())
    }

    @Test
    fun `a tap on the text edits the top highlight first, then closes the selection`() {
        val state =
            NovelReaderUiState(
                isLoading = false,
                chapters = listOf(chapter),
                currentChapterPath = "/c1",
                tools = NovelTextToolsState(highlights = listOf(outer, inner)),
            )
        val selecting =
            state
                .copy(tools = state.tools.copy(selection = NovelTextSelection(chapterPath = "/c1", start = 0, end = 3)))

        assertEquals(inner, state.tools.highlightAt(chapter = chapter, offset = 22))
        assertEquals(
            NovelReaderToolEvent.HighlightTapped(1L),
            textToolTap(state = state, chapter = chapter, offset = 22),
        )
        assertEquals(
            NovelReaderToolEvent.HighlightTapped(3L),
            textToolTap(state = selecting, chapter = chapter, offset = 50),
        )
        assertEquals(
            NovelReaderToolEvent.SelectionCleared,
            textToolTap(state = selecting, chapter = chapter, offset = 90),
        )
        assertNull(textToolTap(state = state, chapter = chapter, offset = 90))
        assertNull(textToolTap(state = state, chapter = chapter, offset = null))
    }
}
