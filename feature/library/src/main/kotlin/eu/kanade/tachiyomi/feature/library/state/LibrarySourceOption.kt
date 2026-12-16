package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable

@Immutable
data class LibrarySourceOption(
    val id: Long,
    val name: String,
)
