package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlightColor

/** What the highlight editor opens with: the passage, and the color and note to start from. */
@Immutable
data class NovelHighlightDraft(
    val passage: String,
    val color: NovelHighlightColor = NovelHighlightColor.YELLOW,
    val note: String? = null,
)
