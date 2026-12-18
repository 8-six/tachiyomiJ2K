package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder

/** The decorated text, placeholders and table layouts of a paged chapter, ready to measure and place. */
@Immutable
internal data class PagedBlocks(
    val shownText: AnnotatedString,
    val annotations: List<Pair<String, AnnotatedString.Range<Placeholder>>>,
    val placeholders: List<AnnotatedString.Range<Placeholder>>,
    val inlineContent: Map<String, InlineTextContent>,
    val imageContents: Map<String, InlineTextContent>,
    val drawnTables: NovelDrawnTables,
    val gestures: NovelTableGestures,
    val contentHash: Int,
)
