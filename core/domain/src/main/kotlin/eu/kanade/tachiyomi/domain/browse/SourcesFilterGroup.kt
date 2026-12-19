package eu.kanade.tachiyomi.domain.browse

/**
 * One language switch of the sources filter screen. [rows] is empty while the language is off, and holds only the
 * sources that match the query. [isAllChecked] covers every source of the language, and the "All sources" checkbox
 * is shown only without a query, as in J2K.
 */
data class SourcesFilterGroup(
    val language: String,
    val isEnabled: Boolean,
    val isAllChecked: Boolean,
    val isAllVisible: Boolean,
    val rows: List<SourcesFilterRow>,
)
