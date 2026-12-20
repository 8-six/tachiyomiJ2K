package eu.kanade.tachiyomi.feature.library.categories

import eu.kanade.tachiyomi.core.data.CategoryDetails
import eu.kanade.tachiyomi.core.domain.MediaKind

sealed interface CategoriesEvent {
    /** The screen opened for the library tab of [kind]. */
    data class Opened(
        val kind: MediaKind,
    ) : CategoriesEvent

    /** Create a category named [name] with the Manage category boxes set to [flags]. */
    data class Created(
        val name: String,
        val flags: CategoryFlags = CategoryFlags(),
        val details: CategoryDetails = CategoryDetails(),
    ) : CategoriesEvent

    /** Save the Manage category dialog: a new [name] and the boxes set to [flags]. */
    data class Edited(
        val id: Long,
        val name: String,
        val flags: CategoryFlags = CategoryFlags(),
        val details: CategoryDetails = CategoryDetails(),
    ) : CategoriesEvent

    data class Deleted(
        val id: Long,
    ) : CategoriesEvent

    /** A drag or a move action left the categories in this order. */
    data class Reordered(
        val ids: List<Long>,
    ) : CategoriesEvent

    /** Sort the categories once; the result becomes their saved order. */
    data class SortRequested(
        val mode: CategorySortMode,
    ) : CategoriesEvent

    data class DeleteUndone(
        val noticeId: Long,
    ) : CategoriesEvent

    data class NoticeDismissed(
        val noticeId: Long,
    ) : CategoriesEvent
}
