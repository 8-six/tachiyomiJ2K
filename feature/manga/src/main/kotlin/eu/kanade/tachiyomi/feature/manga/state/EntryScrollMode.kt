package eu.kanade.tachiyomi.feature.manga.state

/** How J2K's scroll bubble names the chapter list: by volume, season, tens of chapters, or each chapter. */
enum class EntryScrollMode {
    CHAPTER,
    VOLUME,
    SEASON,
    TENS_OF_CHAPTERS,
}
