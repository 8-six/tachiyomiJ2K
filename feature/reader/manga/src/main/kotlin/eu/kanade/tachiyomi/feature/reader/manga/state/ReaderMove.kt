package eu.kanade.tachiyomi.feature.reader.manga.state

/** A one-shot move the viewer performs; [id] makes repeated moves to the same target distinct. */
sealed interface ReaderMove {
    val id: Long

    /** Moves a pager to [item]: 0 is the previous chapter transition, pages follow, the next transition is last. */
    data class ToItem(
        override val id: Long,
        val item: Int,
        val isAnimated: Boolean,
    ) : ReaderMove

    /** Scrolls a long strip by three quarters of its height, J2K's tap step, down for 1 and up for -1. */
    data class Scroll(
        override val id: Long,
        val direction: Int,
        val isAnimated: Boolean,
    ) : ReaderMove
}
