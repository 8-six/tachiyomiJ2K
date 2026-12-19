package eu.kanade.tachiyomi.core.track.mangabaka

import kotlinx.serialization.Serializable

/** A page of the extra covers of a series, with the address of the next page if there is one. */
@Serializable
internal data class MangaBakaImagesPage(
    val data: List<MangaBakaImage>,
    val pagination: Pagination? = null,
) {
    @Serializable
    data class Pagination(
        val next: String? = null,
    )
}
