package eu.kanade.tachiyomi.domain.browse

/**
 * One language of the sources filter screen. [rows] holds the sources that match the query, none of them checked while
 * the language is off. [count] and [checkedCount] cover every source of the language, whatever the query.
 */
data class SourcesFilterGroup(
    val language: String,
    val isEnabled: Boolean,
    val count: Int,
    val checkedCount: Int,
    val rows: List<SourcesFilterRow>,
) {
    val isAllChecked: Boolean
        get() = checkedCount == count
}
