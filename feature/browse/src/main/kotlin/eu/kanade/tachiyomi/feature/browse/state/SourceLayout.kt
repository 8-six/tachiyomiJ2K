package eu.kanade.tachiyomi.feature.browse.state

private const val LIST_VALUE = 0
private const val COMPACT_VALUE = 1
private const val COMFORTABLE_VALUE = 2
private const val COVER_ONLY_VALUE = 3

/** How a source shows its works, under the numbers that J2K's `pref_display_library_layout` gives the same looks. */
enum class SourceLayout(
    val storedValue: Int,
) {
    LIST(LIST_VALUE),

    /** The title on the cover. */
    COMPACT(COMPACT_VALUE),

    /** The title under the cover. */
    COMFORTABLE(COMFORTABLE_VALUE),
    COVER_ONLY(COVER_ONLY_VALUE),
    ;

    companion object {
        /** The library's row of covers has no match here, where there is one list, and shows as a grid. */
        fun fromStored(value: Int): SourceLayout =
            entries.firstOrNull { layout -> layout.storedValue == value } ?: COMFORTABLE
    }
}

/** What shows when a source picked [own], or nothing. A compact grid has no titles where the library's has none. */
internal fun SourceLayout.orOwn(own: SourceLayout?): SourceLayout =
    when (own) {
        null -> this
        SourceLayout.COMPACT -> if (this == SourceLayout.COVER_ONLY) this else own
        SourceLayout.LIST, SourceLayout.COMFORTABLE, SourceLayout.COVER_ONLY -> own
    }
