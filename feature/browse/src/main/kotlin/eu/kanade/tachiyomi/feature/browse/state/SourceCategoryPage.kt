package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable

/** The source category dialog on show: J2K's picker, its manager and the steps of the manager. */
@Immutable
sealed interface SourceCategoryPage {
    data object Picker : SourceCategoryPage

    data object Manager : SourceCategoryPage

    data object Naming : SourceCategoryPage

    @Immutable
    data class Editing(
        val name: String,
        val memberIds: Set<Long>,
        val isNew: Boolean,
    ) : SourceCategoryPage

    data class Deleting(
        val name: String,
    ) : SourceCategoryPage
}
