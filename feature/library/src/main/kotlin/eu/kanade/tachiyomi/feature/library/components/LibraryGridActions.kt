package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent

/** What the library's list can do with a work and a category. */
@Immutable
internal data class LibraryGridActions(
    val onEvent: (LibraryEvent) -> Unit = {},
    val onEntryClick: (WorkKey) -> Unit = {},
    /** Opens the categories of one work. */
    val onCategories: (WorkKey) -> Unit = {},
    /** Opens the panel on the categories. */
    val onCategoriesEdit: () -> Unit = {},
    /** Asks how much of one work goes. */
    val onRemove: (WorkKey) -> Unit = {},
    /** A swipe of the page to what comes after it. */
    val onSwipeToNext: () -> Unit = {},
)
