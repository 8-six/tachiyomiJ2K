package eu.kanade.tachiyomi.core.track.kavita

import kotlinx.serialization.Serializable

/** A volume of a series, with its [chapters], as `GET /api/Series/volumes` answers it. */
@Serializable
data class VolumeDto(
    val id: Int,
    val number: Int,
    val name: String,
    val pages: Int,
    val pagesRead: Int,
    val lastModified: String,
    val created: String,
    val seriesId: Int,
    val chapters: List<ChapterDto> = emptyList(),
)
