package eu.kanade.tachiyomi.feature.browse.state

sealed interface SourceCategoryEvent {
    data object PickerOpened : SourceCategoryEvent

    /** An empty [name] shows every source. */
    data class Picked(
        val name: String,
    ) : SourceCategoryEvent

    data object ManagerOpened : SourceCategoryEvent

    data object NewClicked : SourceCategoryEvent

    data class Named(
        val name: String,
    ) : SourceCategoryEvent

    data class EditClicked(
        val name: String,
    ) : SourceCategoryEvent

    data class MemberToggled(
        val sourceId: Long,
    ) : SourceCategoryEvent

    data object Saved : SourceCategoryEvent

    data object DeleteClicked : SourceCategoryEvent

    data object DeleteConfirmed : SourceCategoryEvent

    data object Dismissed : SourceCategoryEvent
}
