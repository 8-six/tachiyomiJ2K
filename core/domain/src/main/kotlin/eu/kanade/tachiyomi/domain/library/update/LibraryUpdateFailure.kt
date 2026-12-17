package eu.kanade.tachiyomi.domain.library.update

data class LibraryUpdateFailure(
    val work: LibraryUpdateWork,
    val reason: String,
)
