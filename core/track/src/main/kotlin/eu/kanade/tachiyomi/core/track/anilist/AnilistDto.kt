package eu.kanade.tachiyomi.core.track.anilist

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The shapes of AniList's GraphQL answers that the tracker reads. */
internal object AnilistDto {
    /** A GraphQL answer. A missing `data` (an `errors` answer) is an unreadable response. */
    @Serializable
    data class Response<T>(
        val data: T,
    )

    @Serializable
    data class ViewerData(
        @SerialName("Viewer")
        val viewer: Viewer,
    )

    @Serializable
    data class Viewer(
        val id: Int,
        val mediaListOptions: MediaListOptions,
    )

    @Serializable
    data class MediaListOptions(
        val scoreFormat: String,
    )

    @Serializable
    data class SearchData(
        @SerialName("Page")
        val page: MediaPage,
    )

    @Serializable
    data class MediaPage(
        val media: List<Media>,
    )

    @Serializable
    data class Media(
        val id: Long,
        val title: Title,
        val coverImage: CoverImage = CoverImage(),
        val description: String? = null,
        val format: String? = null,
        val status: String? = null,
        val chapters: Int? = null,
        val startDate: FuzzyDate? = null,
    )

    @Serializable
    data class Title(
        val userPreferred: String,
    )

    @Serializable
    data class CoverImage(
        val large: String = "",
    )

    @Serializable
    data class FuzzyDate(
        val year: Int? = null,
        val month: Int? = null,
        val day: Int? = null,
    )

    @Serializable
    data class LibraryData(
        @SerialName("Page")
        val page: MediaListPage,
    )

    @Serializable
    data class MediaListPage(
        val mediaList: List<MediaListEntry>,
    )

    @Serializable
    data class MediaListEntry(
        val id: Long,
        val status: String,
        val scoreRaw: Int,
        val progress: Int,
        @SerialName("private")
        val isPrivate: Boolean = false,
        val startedAt: FuzzyDate? = null,
        val completedAt: FuzzyDate? = null,
        val media: Media,
    )

    @Serializable
    data class SaveData(
        @SerialName("SaveMediaListEntry")
        val entry: SavedEntry,
    )

    @Serializable
    data class SavedEntry(
        val id: Long,
        val startedAt: FuzzyDate? = null,
        val completedAt: FuzzyDate? = null,
    )

    @Serializable
    data class RepeatData(
        @SerialName("MediaList")
        val mediaList: Repeat? = null,
    )

    @Serializable
    data class Repeat(
        val repeat: Int? = null,
    )
}
