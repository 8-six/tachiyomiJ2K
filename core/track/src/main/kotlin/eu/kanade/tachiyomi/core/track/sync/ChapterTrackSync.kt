package eu.kanade.tachiyomi.core.track.sync

import eu.kanade.tachiyomi.core.domain.Chapter

/** J2K's two-way progress sync between a work's chapters and a tracker, without touching either. */
object ChapterTrackSync {
    /**
     * Only an unbroken run of chapters from the oldest one follows the tracker, so odd numbering such as "Volume 2
     * Chapter 1" can't mark the whole work read. Chapters without a number take no part.
     */
    fun plan(
        chapters: List<Chapter>,
        remoteLastRead: Float,
    ): TrackSyncPlan {
        // Oldest first by source order; the stored order is not reliable.
        val numbered =
            chapters
                .mapNotNull { chapter -> chapter.number()?.let { number -> NumberedChapter(chapter, number) } }
                .sortedByDescending { numberedChapter -> numberedChapter.chapter.sourceOrder }

        var previous = 0f
        val run =
            numbered.takeWhile { (_, number) ->
                val isInRun = number >= previous && number <= remoteLastRead

                previous = number
                isInRun
            }

        val toMarkRead = run.filterNot { (chapter, _) -> chapter.isRead }

        val localLastRead =
            numbered
                .sortedBy { numberedChapter -> numberedChapter.number }
                .takeWhile { numberedChapter -> numberedChapter.chapter.isRead }
                .lastOrNull()
                ?.number
                ?: 0f

        return TrackSyncPlan(
            chaptersToMarkRead = toMarkRead.map { numberedChapter -> numberedChapter.chapter.path },
            localLastRead = localLastRead,
        )
    }

    /** The newest chapter number among [paths] of [chapters], null when none of them has a number. */
    fun newest(
        chapters: List<Chapter>,
        paths: Collection<String>,
    ): Float? {
        val picked = paths.toSet()

        return chapters
            .filter { chapter -> chapter.path in picked }
            .mapNotNull { chapter -> chapter.number() }
            .maxOrNull()
    }

    // J2K's isRecognizedNumber: sources store -1 for a chapter they couldn't number.
    private fun Chapter.number(): Float? = chapterNumber?.takeIf { it >= 0 }?.toFloat()

    private data class NumberedChapter(
        val chapter: Chapter,
        val number: Float,
    )
}
