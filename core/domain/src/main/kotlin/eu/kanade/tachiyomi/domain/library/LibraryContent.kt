package eu.kanade.tachiyomi.domain.library

data class LibraryContent(
    val description: String? = null,
    val tags: List<String> = emptyList(),
)
