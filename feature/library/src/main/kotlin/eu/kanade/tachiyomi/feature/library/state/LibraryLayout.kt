package eu.kanade.tachiyomi.feature.library.state

private const val LAYOUT_LIST_VALUE = 0
private const val LAYOUT_COMPACT_GRID_VALUE = 1
private const val LAYOUT_COMFORTABLE_GRID_VALUE = 2
private const val LAYOUT_COVER_ONLY_GRID_VALUE = 3
private const val LAYOUT_ROW_VALUE = 4

enum class LibraryLayout(
    val storedValue: Int,
) {
    LIST(LAYOUT_LIST_VALUE),
    COMPACT_GRID(LAYOUT_COMPACT_GRID_VALUE),
    COMFORTABLE_GRID(LAYOUT_COMFORTABLE_GRID_VALUE),
    COVER_ONLY_GRID(LAYOUT_COVER_ONLY_GRID_VALUE),

    /** Each category as one row of covers that scrolls sideways. */
    ROW(LAYOUT_ROW_VALUE),
    ;

    /** A grid of covers, wherever it puts the titles. */
    val isGrid: Boolean
        get() = this == COMPACT_GRID || this == COMFORTABLE_GRID || this == COVER_ONLY_GRID

    companion object {
        fun fromStored(value: Int): LibraryLayout =
            entries.firstOrNull { layout -> layout.storedValue == value } ?: COMFORTABLE_GRID
    }
}
