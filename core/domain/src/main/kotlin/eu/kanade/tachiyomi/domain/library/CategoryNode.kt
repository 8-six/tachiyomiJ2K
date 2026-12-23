package eu.kanade.tachiyomi.domain.library

/** A category and how many parents it sits under. */
data class CategoryNode<T>(
    val item: T,
    val depth: Int,
)
