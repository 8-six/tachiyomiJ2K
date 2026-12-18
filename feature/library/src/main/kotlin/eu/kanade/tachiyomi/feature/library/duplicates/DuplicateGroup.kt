package eu.kanade.tachiyomi.feature.library.duplicates

import androidx.compose.runtime.Immutable

/** Works of one kind whose titles match, in source order. */
@Immutable
data class DuplicateGroup(
    val entries: List<DuplicateEntry>,
)
