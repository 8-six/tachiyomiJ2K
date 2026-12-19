package eu.kanade.tachiyomi.core.novel.document

enum class ChapterFailureKind {
    EMPTY,
    INVALID,
    PROTECTED,
    AUTHENTICATION,
    CHALLENGE,
    REMOVED,
    RATE_LIMITED,
    UNAVAILABLE,
    TIMEOUT,
    PLUGIN,
}
