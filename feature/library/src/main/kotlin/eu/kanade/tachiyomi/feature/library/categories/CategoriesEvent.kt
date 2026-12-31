package eu.kanade.tachiyomi.feature.library.categories

import eu.kanade.tachiyomi.core.data.CategoryDetails

sealed interface CategoriesEvent {
    /** The panel opened. */
    data object Opened : CategoriesEvent

    data class Created(
        val name: String,
    ) : CategoriesEvent

    /** Save the category [id] with this [name], these [flags] and [details]. */
    data class Edited(
        val id: Long,
        val name: String,
        val flags: CategoryFlags = CategoryFlags(),
        val details: CategoryDetails = CategoryDetails(),
    ) : CategoriesEvent

    data class Deleted(
        val ids: Set<Long>,
    ) : CategoriesEvent

    /** Leaves the categories [ids] out of the library's list, or puts them back. */
    data class HiddenChanged(
        val ids: Set<Long>,
        val isHidden: Boolean,
    ) : CategoriesEvent

    /** A drag or a move action left the categories in this order. */
    data class Reordered(
        val ids: List<Long>,
    ) : CategoriesEvent

    /** The category the library opens on, 0 for the last one seen. */
    data class OpeningPicked(
        val id: Int,
    ) : CategoriesEvent

    /** Where a new work goes, as [CategoriesUiState.newWorksId] tells it. */
    data class NewWorksPicked(
        val id: Int,
    ) : CategoriesEvent

    data class DeleteUndone(
        val noticeId: Long,
    ) : CategoriesEvent

    data class NoticeDismissed(
        val noticeId: Long,
    ) : CategoriesEvent
}
