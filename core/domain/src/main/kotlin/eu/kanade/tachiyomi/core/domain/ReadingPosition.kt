package eu.kanade.tachiyomi.core.domain

sealed interface ReadingPosition {
    val index: Long

    data class Page(
        override val index: Long,
    ) : ReadingPosition

    data class Text(
        override val index: Long,
    ) : ReadingPosition
}
