package eu.kanade.tachiyomi.domain.library

data class LibraryPublication(
    val status: PublicationStatus = PublicationStatus.UNKNOWN,
    val seriesType: SeriesType? = null,
)
