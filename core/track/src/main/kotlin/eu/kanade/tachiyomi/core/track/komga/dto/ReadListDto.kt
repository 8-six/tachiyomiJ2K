package eu.kanade.tachiyomi.core.track.komga.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A Komga read list, as `/api/v1/readlists/{id}` answers it. */
@Serializable
data class ReadListDto(
    val id: String,
    val name: String,
    val bookIds: List<String>,
    val createdDate: String,
    val lastModifiedDate: String,
    @SerialName("filtered")
    val isFiltered: Boolean,
)
