package eu.kanade.tachiyomi.core.track.suwayomi

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A manga of the Suwayomi server, as J2K's `MangaDataClass`; the fields J2K required stay required. */
@Serializable
internal data class MangaDataClass(
    val id: Int,
    val sourceId: String,
    val url: String,
    val title: String,
    val thumbnailUrl: String?,
    @SerialName("initialized") val isInitialized: Boolean,
    val artist: String?,
    val author: String?,
    val description: String?,
    val genre: List<String>,
    val status: String,
    @SerialName("inLibrary") val isInLibrary: Boolean,
    val inLibraryAt: Long,
    val source: SourceDataClass?,
    val meta: Map<String, String>,
    val realUrl: String?,
    val lastFetchedAt: Long?,
    val chaptersLastFetchedAt: Long?,
    @SerialName("freshData") val hasFreshData: Boolean,
    val unreadCount: Long?,
    val downloadCount: Long?,
    // Nullable on the server, but set once the manga has been fetched, which `/full` does.
    val chapterCount: Long,
    val lastChapterRead: ChapterDataClass?,
    val age: Long?,
    val chaptersAge: Long?,
)
