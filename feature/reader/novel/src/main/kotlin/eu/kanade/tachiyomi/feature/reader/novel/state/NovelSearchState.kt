package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.novel.text.NovelTextSearch

/** Search in the current chapter: its [matches] in reading order and the [index] of the one shown. */
data class NovelSearchState(
    val isOpen: Boolean = false,
    val query: String = "",
    val chapterPath: String = "",
    val matches: List<NovelTextSearch.Match> = emptyList(),
    val index: Int = -1,
) {
    val current: NovelTextSearch.Match?
        get() = matches.getOrNull(index)
}

/** The matches of [query] in [text]; the first shown is the first one at or after [offset], as in J2K. */
internal fun NovelSearchState.searched(
    query: String,
    chapterPath: String,
    text: String,
    offset: Long,
): NovelSearchState {
    val found = NovelTextSearch(text).find(query)
    val first = found.indexOfFirst { match -> match.start >= offset }.takeIf { at -> at >= 0 } ?: 0

    return copy(
        query = query,
        chapterPath = chapterPath,
        matches = found,
        index = if (found.isEmpty()) -1 else first,
    )
}

/** The next match, back to the first after the last one. */
internal fun NovelSearchState.next(): NovelSearchState =
    if (matches.isEmpty()) this else copy(index = (index + 1) % matches.size)

/** The previous match, on to the last before the first one. */
internal fun NovelSearchState.previous(): NovelSearchState =
    if (matches.isEmpty()) this else copy(index = (index - 1 + matches.size) % matches.size)
