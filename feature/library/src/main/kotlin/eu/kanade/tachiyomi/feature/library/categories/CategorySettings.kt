package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout

/** What is chosen for one category, besides its own row. */
@Immutable
internal data class CategorySettings(
    val layout: LibraryLayout,
    val flags: CategoryFlags = CategoryFlags(),
    val parents: List<String> = emptyList(),
    val isHidden: Boolean = false,
)
