package eu.kanade.tachiyomi.domain.browse

data class SourcesFilterSettings(
    val enabledLanguages: Set<String> = emptySet(),
    val hiddenIds: Set<String> = emptySet(),
    val sort: SourcesSort = SourcesSort.ALPHA,
    val isShowingNsfw: Boolean = true,
    val query: String = "",
)
