package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlightColor
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelMarkKind
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextMark

private const val SELECTION_ALPHA = 0.35f
private const val CURRENT_MATCH_ALPHA = 0.7f
private const val MATCH_ALPHA = 0.3f

/** The colors of the marks: the highlight palette, and the theme [accent] for search matches and the selection. */
@Immutable
internal data class NovelMarkColors(
    val accent: Color,
)

internal fun NovelMarkColors.colorOf(mark: NovelTextMark): Color =
    when (mark.kind) {
        NovelMarkKind.HIGHLIGHT -> NovelHighlightColor.fromIndex(mark.colorIndex).background()
        NovelMarkKind.MATCH -> accent.copy(alpha = MATCH_ALPHA)
        NovelMarkKind.CURRENT_MATCH -> accent.copy(alpha = CURRENT_MATCH_ALPHA)
        NovelMarkKind.SELECTION -> accent.copy(alpha = SELECTION_ALPHA)
    }
