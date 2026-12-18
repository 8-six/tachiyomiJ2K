package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelPage

/** One chapter layout and the pages cut from it, kept together so the pager redraws only when both change. */
@Immutable
internal data class PagedLayout(
    val text: TextLayoutResult,
    val pages: List<NovelPage>,
    val color: Color,
    val content: PagedContent,
)
