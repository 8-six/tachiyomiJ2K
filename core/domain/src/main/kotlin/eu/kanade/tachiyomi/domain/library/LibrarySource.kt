package eu.kanade.tachiyomi.domain.library

data class LibrarySource(
    val name: String = "",
    val languageTag: String? = null,
    val isLocal: Boolean = false,
)
