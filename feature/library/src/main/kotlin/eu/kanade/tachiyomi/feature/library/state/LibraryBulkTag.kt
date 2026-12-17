package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable

/** A tag in the bulk edit's "Shared tags"; [isCustom] tags were added by the user and show tinted, as in J2K. */
@Immutable
data class LibraryBulkTag(
    val name: String,
    val isCustom: Boolean = false,
)
