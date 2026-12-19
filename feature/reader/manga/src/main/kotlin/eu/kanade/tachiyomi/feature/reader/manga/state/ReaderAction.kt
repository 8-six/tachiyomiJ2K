package eu.kanade.tachiyomi.feature.reader.manga.state

/** What a tap or a key asks the reader to do, before the reading direction turns it into a page or chapter. */
enum class ReaderAction {
    TOGGLE_MENU,
    NEXT,
    PREVIOUS,
    LEFT,
    RIGHT,
    NEXT_CHAPTER,
    PREVIOUS_CHAPTER,
    LEFT_CHAPTER,
    RIGHT_CHAPTER,
}
