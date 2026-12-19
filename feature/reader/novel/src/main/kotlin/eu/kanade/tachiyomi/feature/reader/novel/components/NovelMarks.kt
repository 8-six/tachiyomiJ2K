package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextMark

/** The marks to paint behind a text, in drawing order, and the colors to paint them in. */
@Immutable
internal data class NovelMarks(
    val marks: List<NovelTextMark>,
    val colors: NovelMarkColors,
)
