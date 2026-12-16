package eu.kanade.tachiyomi.core.track.hikka.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The user's entry for a manga; [startDate] and [endDate] are epoch seconds. */
@Serializable
internal data class HKRead(
    val reference: String,
    val note: String?,
    val updated: Long,
    val created: Long,
    val status: String,
    val chapters: Int,
    val volumes: Int,
    val rereads: Int,
    val score: Int,
    @SerialName("start_date") val startDate: Long? = null,
    @SerialName("end_date") val endDate: Long? = null,
    val content: HKManga? = null,
)
