package eu.kanade.tachiyomi.core.data

data class LibraryState(
    val categories: List<CategoryRecord> = emptyList(),
    val works: List<WorkRecord> = emptyList(),
)
