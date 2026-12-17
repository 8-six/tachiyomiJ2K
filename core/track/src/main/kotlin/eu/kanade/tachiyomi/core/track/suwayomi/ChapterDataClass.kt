package eu.kanade.tachiyomi.core.track.suwayomi

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A chapter of the Suwayomi server, as J2K's `ChapterDataClass`. */
@Serializable
internal data class ChapterDataClass(
    val id: Int,
    val url: String,
    val name: String,
    val uploadDate: Long,
    val chapterNumber: Float,
    val scanlator: String?,
    val mangaId: Int,
    @SerialName("read") val isRead: Boolean,
    @SerialName("bookmarked") val isBookmarked: Boolean,
    /** Last read page, zero means not read/no data. */
    val lastPageRead: Int,
    val lastReadAt: Long,
    /** This chapter's index, starts with 1; the server's chapter endpoints take it. */
    val index: Int,
    /** The date the server first saw this chapter. */
    val fetchedAt: Long,
    @SerialName("downloaded") val isDownloaded: Boolean,
    val pageCount: Int,
    /** Total chapter count, used to calculate if there's a next and prev chapter. */
    val chapterCount: Int?,
    /** Client specific values. */
    val meta: Map<String, String>,
)
