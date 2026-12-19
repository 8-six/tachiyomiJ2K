package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** The color and table gestures of a paged chapter's overlays, both independent of its layout. */
@Immutable
internal data class PagedAppearance(
    val color: Color,
    val gestures: NovelTableGestures,
)
