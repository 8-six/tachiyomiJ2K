package eu.kanade.tachiyomi.feature.reader.manga.state

/** Where a [ReaderAction] leads in the current reading mode. */
sealed interface NavigationTarget {
    data object None : NavigationTarget

    data object ToggleMenu : NavigationTarget

    data class Item(
        val index: Int,
    ) : NavigationTarget

    data class Scroll(
        val direction: Int,
    ) : NavigationTarget

    data object NextChapter : NavigationTarget

    data object PreviousChapter : NavigationTarget

    /** One page back from the start of the chapter. */
    data object PreviousChapterEnd : NavigationTarget
}
