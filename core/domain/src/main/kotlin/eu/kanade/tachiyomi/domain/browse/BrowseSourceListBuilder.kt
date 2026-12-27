package eu.kanade.tachiyomi.domain.browse

import eu.kanade.tachiyomi.core.domain.MediaKind

/** J2K's `SourcePresenter` list: what Browse shows of the installed catalogue sources, each of them once. */
object BrowseSourceListBuilder {
    // Catalogues without a language go last, as in J2K.
    private val languageOrder =
        Comparator<String> { first, second ->
            when {
                first.isEmpty() && second.isNotEmpty() -> 1
                second.isEmpty() && first.isNotEmpty() -> -1
                else -> first.compareTo(second)
            }
        }

    // Repositories by URL, then unknown repositories, then Local.
    private val repositoryOrder =
        compareBy<BrowseSection>(
            { it is BrowseSection.Local },
            { (it as? BrowseSection.Repository)?.url == null },
            { (it as? BrowseSection.Repository)?.url },
        )

    fun build(
        sources: List<BrowseSource>,
        settings: BrowseSourcesSettings,
    ): BrowseSourceList {
        val enabled = enabledSources(sources = sources, settings = settings)
        val isShowingContentTypeFilter = enabled.count { it.kind == MediaKind.NOVEL } in 1 until enabled.size
        val contentType = if (isShowingContentTypeFilter) settings.contentType else SourceContentType.ALL
        val query = settings.query.trim()

        val rows =
            enabled
                .asSequence()
                .filter { source -> contentType.matches(source.kind) && source.matches(query) }
                .sortedWith(compareBy(languageOrder) { source -> source.language })
                .map { source -> source.toRow(settings) }
                .toList()

        // A search lists every match in one group.
        val (pinned, unpinned) = rows.partition { row -> row.isPinned && query.isEmpty() }
        // The last used source leads. Unlike J2K, not once it is hidden: here it would come back into the same list.
        val others = unpinned.sortedByDescending { row -> row.isLastUsed }

        return BrowseSourceList(
            pinned = pinned,
            others =
                when {
                    others.isEmpty() -> emptyList()
                    query.isEmpty() && settings.isGroupedByRepository -> repositoryGroups(others)
                    else -> listOf(BrowseSourceGroup(section = BrowseSection.All, rows = others))
                },
            isShowingContentTypeFilter = isShowingContentTypeFilter,
        )
    }

    private fun enabledSources(
        sources: List<BrowseSource>,
        settings: BrowseSourcesSettings,
    ): List<BrowseSource> =
        sources
            .sortedBy { source -> "(${source.language}) ${source.name}" }
            .filter { source ->
                (source.language in settings.enabledLanguages || source.isLocal) &&
                    source.id.toString() !in settings.hiddenIds &&
                    (settings.isShowingNsfw || !source.isNsfw) &&
                    (settings.categoryIds == null || source.id in settings.categoryIds)
            }

    private fun repositoryGroups(rows: List<BrowseSourceRow>): List<BrowseSourceGroup> =
        rows
            .groupBy { row -> row.source.repositorySection() }
            .toSortedMap(repositoryOrder)
            .map { (section, members) -> BrowseSourceGroup(section = section, rows = members) }

    private fun BrowseSource.toRow(settings: BrowseSourcesSettings): BrowseSourceRow =
        BrowseSourceRow(
            source = this,
            isPinned = id.toString() in settings.pinnedIds,
            isLastUsed = id == settings.lastUsedId,
        )

    private fun BrowseSource.repositorySection(): BrowseSection =
        if (isLocal) BrowseSection.Local else BrowseSection.Repository(repository)

    private fun BrowseSource.matches(query: String): Boolean =
        query.isEmpty() || name.contains(query, ignoreCase = true)
}
