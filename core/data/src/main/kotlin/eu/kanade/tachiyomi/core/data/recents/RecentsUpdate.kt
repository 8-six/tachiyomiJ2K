package eu.kanade.tachiyomi.core.data.recents

/** A chapter that a library update found, for the Updates list. */
data class RecentsUpdate(
    val work: RecentsWork,
    val chapter: RecentsChapter,
)
