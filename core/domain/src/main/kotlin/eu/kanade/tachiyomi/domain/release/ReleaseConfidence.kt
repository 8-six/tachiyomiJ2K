package eu.kanade.tachiyomi.domain.release

enum class ReleaseConfidence {
    /** The last releases came at even intervals. */
    REGULAR,

    /** The interval varies, the work is late, or only the dates chapters were found are known. */
    ROUGH,
}
