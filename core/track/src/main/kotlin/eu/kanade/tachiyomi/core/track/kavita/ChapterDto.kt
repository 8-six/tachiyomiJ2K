package eu.kanade.tachiyomi.core.track.kavita

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A chapter of a volume. [number] is text, with a comma or a dot as decimal separator, and empty for specials. */
@Serializable
data class ChapterDto(
    val id: Int? = -1,
    val range: String? = "",
    val number: String? = "-1",
    val pages: Int? = 0,
    val isSpecial: Boolean? = false,
    val title: String? = "",
    val pagesRead: Int? = 0,
    @SerialName("coverImageLocked")
    val isCoverImageLocked: Boolean? = false,
    val volumeId: Int? = -1,
    val created: String? = "",
)
