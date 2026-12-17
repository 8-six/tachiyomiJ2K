package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable

/** A choice of the bulk edit's status or series type for every picked work. */
@Immutable
sealed interface LibraryBulkPick<out T> {
    /** Each work keeps its own value; the dialog opens here when the works differ. */
    data object Unchanged : LibraryBulkPick<Nothing>

    /** J2K's "Source default": each work goes back to what its source says. */
    data object Source : LibraryBulkPick<Nothing>

    data class Value<out T>(
        val value: T,
    ) : LibraryBulkPick<T>
}

/** The pick the dialog opens with: the value every work shares, or [LibraryBulkPick.Unchanged]. */
internal fun <T> initialPick(value: T?): LibraryBulkPick<T> =
    value?.let { shared -> LibraryBulkPick.Value(shared) } ?: LibraryBulkPick.Unchanged
