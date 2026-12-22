package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** The open "preferred service for details" pick; [selected] is 0 while the settings' order decides. */
@Immutable
data class EntryServicePick(
    val services: List<EntryDetailsService>,
    val selected: Int,
)
