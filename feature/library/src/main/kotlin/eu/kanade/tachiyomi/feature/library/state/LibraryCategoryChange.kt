package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.CategoryKey

/** What the dialog's checks change: categories to add the picked works to and to take them out of. */
@Immutable
data class LibraryCategoryChange(
    val added: Set<CategoryKey>,
    val removed: Set<CategoryKey>,
) {
    val isEmpty: Boolean get() = added.isEmpty() && removed.isEmpty()
}
