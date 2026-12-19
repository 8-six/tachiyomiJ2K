package eu.kanade.tachiyomi.feature.reader.manga.state

/** Which page of a long press an action works on: the only page, one page of a spread, or the spread as one image. */
enum class PageTarget {
    SINGLE,
    FIRST,
    SECOND,
    COMBINED,
}
