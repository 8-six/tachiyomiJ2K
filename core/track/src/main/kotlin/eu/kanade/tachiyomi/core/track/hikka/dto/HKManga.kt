package eu.kanade.tachiyomi.core.track.hikka.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A manga of Hikka; [startDate] is epoch seconds and [read] holds the user's entry when logged in. */
@Serializable
internal data class HKManga(
    @SerialName("data_type") val dataType: String,
    @SerialName("title_original") val titleOriginal: String,
    @SerialName("media_type") val mediaType: String?,
    @SerialName("title_ua") val titleUa: String? = null,
    @SerialName("title_en") val titleEn: String? = null,
    val chapters: Int? = null,
    val volumes: Int? = null,
    @SerialName("translated_ua") val isTranslatedUa: Boolean,
    val status: String,
    val image: String,
    val year: Int? = null,
    @SerialName("scored_by") val scoredBy: Int,
    val score: Double,
    val slug: String,
    @SerialName("start_date") val startDate: Long? = null,
    val read: List<HKRead>? = emptyList(),
)
