package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.runtime.Immutable

/** What a tap, a long press and a drag on a table cell do, given the offset of the chapter text under them. */
@Immutable
internal data class NovelTableGestures(
    val onTap: (Int) -> Unit,
    val onLongPress: (Int) -> Unit,
    val onDrag: (Int) -> Unit,
)
