package eu.kanade.tachiyomi.domain.library

data class LibraryDetails(
    val credits: LibraryCredits = LibraryCredits(),
    val content: LibraryContent = LibraryContent(),
    val source: LibrarySource = LibrarySource(),
    val publication: LibraryPublication = LibraryPublication(),
    val category: LibraryCategory? = null,
    val activity: LibraryActivity = LibraryActivity(),
)
