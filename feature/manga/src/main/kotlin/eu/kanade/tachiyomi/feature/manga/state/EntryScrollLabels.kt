package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** The bubble label of every chapter list item, wrapped so Compose treats the list as stable. */
@Immutable
internal data class EntryScrollLabels(
    val items: List<EntryScrollBubble>,
)
