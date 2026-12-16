package eu.kanade.tachiyomi.domain.library

enum class LibrarySort(
    private val categoryStart: Char,
) {
    TITLE('a'),
    LAST_READ('g'),
    LATEST_CHAPTER('c'),
    UNREAD('e'),
    TOTAL_CHAPTERS('i'),
    DATE_ADDED('k'),
    DATE_FETCHED('m'),
    DRAG_AND_DROP('D'),
    RANDOM('u'),
    AUTHOR('o'),
    ARTIST('q'),
    SOURCE('s'),
    ;

    fun categoryValue(isAscending: Boolean): Char =
        if (isAscending || this == DRAG_AND_DROP) categoryStart else categoryStart + 1

    companion object {
        private val byCategoryValue: Map<Char, Pair<LibrarySort, Boolean>> =
            buildMap {
                LibrarySort.entries.forEach { sort ->
                    if (sort == DRAG_AND_DROP) {
                        put('D', sort to true)
                    } else {
                        put(sort.categoryStart, sort to true)
                        put(sort.categoryStart + 1, sort to false)
                    }
                }
            }

        fun fromCategoryValue(value: Char?): Pair<LibrarySort, Boolean>? = value?.let(byCategoryValue::get)
    }
}
