package eu.kanade.tachiyomi.feature.reader.novel.state

/**
 * The chapters the continuous reader keeps loaded around the current one. Reading goes forward, so two chapters stay
 * ahead and one behind; anything farther is dropped to bound memory.
 */
internal object NovelChapterWindow {
    const val CHAPTERS_BEHIND = 1
    const val CHAPTERS_AHEAD = 2

    fun trimmed(
        chapters: List<NovelChapterText>,
        currentPath: String,
    ): List<NovelChapterText> {
        val current = chapters.indexOfFirst { chapter -> chapter.path == currentPath }

        if (current < 0) return chapters

        val kept = current - CHAPTERS_BEHIND..current + CHAPTERS_AHEAD

        return chapters.filterIndexed { index, _ -> index in kept }
    }
}
