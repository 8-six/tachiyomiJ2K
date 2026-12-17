package eu.kanade.tachiyomi.feature.reader.manga.state

/** What a tap does; LEFT and RIGHT follow the screen, so their page depends on the reading direction. */
enum class TapRegion {
    MENU,
    PREVIOUS,
    NEXT,
    LEFT,
    RIGHT,
}
