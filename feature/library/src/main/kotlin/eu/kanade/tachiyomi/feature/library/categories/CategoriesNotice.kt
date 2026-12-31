package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable

/** A snackbar over the categories of the panel; [id] tells two equal notices apart so each one shows. */
@Immutable
sealed interface CategoriesNotice {
    val id: Long

    /** J2K's "Category deleted", with Undo. */
    data class Deleted(
        override val id: Long,
        val count: Int = 1,
    ) : CategoriesNotice

    /** The name was taken while the dialog was open, or again before Undo. */
    data class NameTaken(
        override val id: Long,
    ) : CategoriesNotice
}
