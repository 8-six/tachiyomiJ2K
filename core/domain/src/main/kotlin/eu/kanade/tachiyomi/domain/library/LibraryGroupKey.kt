package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.MediaKind

sealed interface LibraryGroupKey {
    data class Category(
        val category: LibraryCategory?,
    ) : LibraryGroupKey

    data class Tag(
        val name: String?,
    ) : LibraryGroupKey

    data class Source(
        val sourceId: Long,
        val name: String,
    ) : LibraryGroupKey

    data class Publication(
        val status: PublicationStatus,
    ) : LibraryGroupKey

    data class Tracking(
        val status: TrackingStatus?,
    ) : LibraryGroupKey

    data class Author(
        val name: String?,
    ) : LibraryGroupKey

    data class Language(
        val languageTag: String?,
    ) : LibraryGroupKey

    data class Kind(
        val kind: MediaKind,
    ) : LibraryGroupKey

    data object All : LibraryGroupKey
}
