package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable

/** One user category on the Edit categories screen. */
@Immutable
data class CategoryRow(
    val id: Long,
    val name: String,
)
