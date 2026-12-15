package eu.kanade.tachiyomi.feature.reader.shared

enum class ChapterContentFailure {
    SOURCE_MISSING,
    UNSUPPORTED_SOURCE,
    FILE_NOT_FOUND,
    PAGE_MISSING,
    UNREADABLE,
    EMPTY,
    NETWORK,
    TOO_LARGE,
}
