package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable

/** A category of the selector; [name] is null for the default category, which the screen names. */
@Immutable
data class LibraryCategoryChoice(
    val id: Long,
    val name: String?,
    val count: Int,
)
