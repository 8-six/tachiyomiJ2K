package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable

/** A snackbar on the Edit categories screen; [id] tells two equal notices apart so each one shows. */
@Immutable
sealed interface CategoriesNotice {
    val id: Long

    /** J2K's "Category deleted", with Undo. */
    data class Deleted(
        override val id: Long,
    ) : CategoriesNotice

    /** The name was taken while the dialog was open, or again before Undo. */
    data class NameTaken(
        override val id: Long,
    ) : CategoriesNotice

    /** J2K's "Categories sorted" after the sort menu persists a new order. */
    data class Sorted(
        override val id: Long,
    ) : CategoriesNotice
}
