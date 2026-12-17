package eu.kanade.tachiyomi.feature.extensions.state

/** What narrows the list: the search, the type chips and the Browse settings J2K reads for its extension sheet. */
data class ExtensionListFilter(
    val query: String = "",
    val kind: KindFilter = KindFilter.ALL,
    val enabledLanguages: Set<String> = emptySet(),
    val isShowingNsfw: Boolean = true,
    val order: InstalledOrder = InstalledOrder.NAME,
)
