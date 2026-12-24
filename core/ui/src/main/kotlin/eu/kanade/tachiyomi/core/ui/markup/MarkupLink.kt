package eu.kanade.tachiyomi.core.ui.markup

import androidx.compose.runtime.Immutable

/** A web address inside [MarkupText.text], from [start] up to [end] exclusive. */
@Immutable
data class MarkupLink(
    val start: Int,
    val end: Int,
    val url: String,
)
