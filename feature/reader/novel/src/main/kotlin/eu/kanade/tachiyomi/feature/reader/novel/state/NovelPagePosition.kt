package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.runtime.Immutable

/** The page the paged mode shows, out of [count]. The transition after the last page has the index after it. */
@Immutable
data class NovelPagePosition(
    val index: Int,
    val count: Int,
) {
    /** The page's number; the transition keeps the last page's. */
    val number: Int
        get() = (index + 1).coerceAtMost(count)

    val isPastEnd: Boolean
        get() = index >= count
}
