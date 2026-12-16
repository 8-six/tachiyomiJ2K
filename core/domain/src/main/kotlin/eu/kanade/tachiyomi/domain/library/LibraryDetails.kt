package eu.kanade.tachiyomi.domain.library

data class LibraryDetails(
    val credits: LibraryCredits = LibraryCredits(),
    val content: LibraryContent = LibraryContent(),
    val source: LibrarySource = LibrarySource(),
    val publication: LibraryPublication = LibraryPublication(),
    val category: LibraryCategory? = null,
    val activity: LibraryActivity = LibraryActivity(),
    val updateStrategy: UpdateStrategy = UpdateStrategy.ALWAYS_UPDATE,
    val filteredScanlators: String? = null,
    val scanlatorPriority: String? = null,
    val smartMergeMode: SmartMergeMode = SmartMergeMode.FOLLOW_GLOBAL,
    val cover: LibraryCover = LibraryCover(),
)
