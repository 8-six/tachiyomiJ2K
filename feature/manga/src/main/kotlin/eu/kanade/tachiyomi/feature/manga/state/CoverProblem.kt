package eu.kanade.tachiyomi.feature.manga.state

enum class CoverProblem {
    TOO_LARGE,
    UNREADABLE,

    /** The service that offered the cover did not give the picture. */
    NOT_LOADED,
}
