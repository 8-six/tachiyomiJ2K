package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

@Immutable
data class EntryDetailsService(
    val id: Int,
    val name: String,
)
