package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.ui.unit.IntRect

/** One item on screen: its lazy key and where it sits. */
internal data class LibraryVisibleItem(
    val key: Any,
    val bounds: IntRect,
)
