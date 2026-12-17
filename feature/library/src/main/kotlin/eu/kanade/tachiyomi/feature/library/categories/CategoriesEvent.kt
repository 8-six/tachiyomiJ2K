package eu.kanade.tachiyomi.feature.library.categories

import eu.kanade.tachiyomi.core.domain.MediaKind

sealed interface CategoriesEvent {
    /** The screen opened for the library tab of [kind]. */
    data class Opened(
        val kind: MediaKind,
    ) : CategoriesEvent

    data class Created(
        val name: String,
    ) : CategoriesEvent

    data class Renamed(
        val id: Long,
        val name: String,
    ) : CategoriesEvent

    data class Deleted(
        val id: Long,
    ) : CategoriesEvent

    /** A drag or a move action left the categories in this order. */
    data class Reordered(
        val ids: List<Long>,
    ) : CategoriesEvent

    data class DeleteUndone(
        val noticeId: Long,
    ) : CategoriesEvent

    data class NoticeDismissed(
        val noticeId: Long,
    ) : CategoriesEvent
}
