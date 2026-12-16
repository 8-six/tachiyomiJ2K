package eu.kanade.tachiyomi.feature.library.state

private const val LAYOUT_LIST_VALUE = 0
private const val LAYOUT_COMPACT_GRID_VALUE = 1
private const val LAYOUT_COMFORTABLE_GRID_VALUE = 2
private const val LAYOUT_COVER_ONLY_GRID_VALUE = 3

enum class LibraryLayout(
    val storedValue: Int,
) {
    LIST(LAYOUT_LIST_VALUE),
    COMPACT_GRID(LAYOUT_COMPACT_GRID_VALUE),
    COMFORTABLE_GRID(LAYOUT_COMFORTABLE_GRID_VALUE),
    COVER_ONLY_GRID(LAYOUT_COVER_ONLY_GRID_VALUE),
    ;

    companion object {
        fun fromStored(value: Int): LibraryLayout =
            entries.firstOrNull { layout -> layout.storedValue == value } ?: COMFORTABLE_GRID
    }
}
