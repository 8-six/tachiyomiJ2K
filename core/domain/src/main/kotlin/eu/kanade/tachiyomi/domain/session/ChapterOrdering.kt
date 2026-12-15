package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.Chapter

// Reading order. Sources list the newest chapter first (source order 0), so J2K reads in descending source order
// (ChapterSort.sortComparator(ignoreAsc = true)).
fun orderedChapters(chapters: List<Chapter>): List<Chapter> =
    chapters.sortedWith(
        compareByDescending<Chapter> { chapter -> chapter.sourceOrder }
            .thenBy { chapter -> chapter.path },
    )
