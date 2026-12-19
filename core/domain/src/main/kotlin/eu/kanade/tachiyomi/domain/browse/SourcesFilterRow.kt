package eu.kanade.tachiyomi.domain.browse

/** [isChecked] is false when the source is in `hidden_catalogues`. */
data class SourcesFilterRow(
    val source: BrowseSource,
    val isChecked: Boolean,
)
