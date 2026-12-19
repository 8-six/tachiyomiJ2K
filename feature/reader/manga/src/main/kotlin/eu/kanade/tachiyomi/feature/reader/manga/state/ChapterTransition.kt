package eu.kanade.tachiyomi.feature.reader.manga.state

/** J2K's transition page: the chapter being left, the one it leads to and how many chapters lie between them. */
data class ChapterTransition(
    val side: TransitionSide,
    val fromTitle: String,
    val toTitle: String?,
    val missingChapters: Int,
)
