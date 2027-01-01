package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.library.components.LibraryFormat

/** What is chosen for one category, besides its own row. */
@Immutable
internal data class CategorySettings(
    val format: LibraryFormat,
    val flags: CategoryFlags = CategoryFlags(),
    val parents: List<String> = emptyList(),
    val isHidden: Boolean = false,
)
