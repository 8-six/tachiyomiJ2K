package eu.kanade.tachiyomi.domain.library

data class LibraryCategory(
    val id: Long,
    val name: String,
    val order: Int = 0,
)
