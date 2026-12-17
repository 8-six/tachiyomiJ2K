package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable

/** A category's place in Download new chapters and the global update; null hides that box. */
@Immutable
data class CategoryFlags(
    val download: CategoryFlag? = null,
    val update: CategoryFlag? = null,
)
