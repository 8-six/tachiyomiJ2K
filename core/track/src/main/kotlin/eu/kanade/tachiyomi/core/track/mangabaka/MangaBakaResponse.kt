package eu.kanade.tachiyomi.core.track.mangabaka

import kotlinx.serialization.Serializable

/**
 * MangaBaka's envelope around every answer: J2K's `MangaBakaItemResult`, `MangaBakaSearchResult`,
 * `MangaBakaListResult` and `MangaBakaUserProfileResponse` in one.
 */
@Serializable
internal data class MangaBakaResponse<T>(
    val data: T,
)
