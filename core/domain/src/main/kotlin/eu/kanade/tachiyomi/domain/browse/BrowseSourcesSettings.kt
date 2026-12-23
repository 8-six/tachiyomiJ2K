package eu.kanade.tachiyomi.domain.browse

/** Ids are kept as the strings that `hidden_catalogues` and `pinned_catalogues` store. */
data class BrowseSourcesSettings(
    val enabledLanguages: Set<String> = emptySet(),
    val hiddenIds: Set<String> = emptySet(),
    val pinnedIds: Set<String> = emptySet(),
    val isShowingNsfw: Boolean = true,
    val contentType: SourceContentType = SourceContentType.ALL,
    val lastUsedId: Long? = null,
    val grouping: BrowseGrouping = BrowseGrouping.LANGUAGE,
    val query: String = "",
    /** The sources of the active source category; null when the list is not limited to one. */
    val categoryIds: Set<Long>? = null,
)
