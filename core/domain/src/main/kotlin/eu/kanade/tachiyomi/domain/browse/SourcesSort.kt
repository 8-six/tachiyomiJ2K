package eu.kanade.tachiyomi.domain.browse

/** `sources_sort`; it orders the sources filter screen only. */
enum class SourcesSort(
    val preferenceValue: Int,
) {
    ALPHA(0),
    ENABLED(1),
    ;

    companion object {
        /** Unknown values read as [ALPHA], as in J2K. */
        fun fromPreference(value: Int): SourcesSort = entries.find { it.preferenceValue == value } ?: ALPHA
    }
}
