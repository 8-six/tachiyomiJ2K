package eu.kanade.tachiyomi.core.ui.markup

import androidx.compose.runtime.Immutable

/** How the part of [MarkupText.text] from [start] up to [end] exclusive is drawn. */
@Immutable
data class MarkupStyle(
    val start: Int,
    val end: Int,
    val mark: MarkupMark,
)
