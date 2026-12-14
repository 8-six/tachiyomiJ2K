package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.Chapter

fun orderedChapters(chapters: List<Chapter>): List<Chapter> =
    chapters.sortedWith(
        compareBy<Chapter> { chapter -> chapter.sourceOrder }
            .thenBy { chapter -> chapter.path },
    )
