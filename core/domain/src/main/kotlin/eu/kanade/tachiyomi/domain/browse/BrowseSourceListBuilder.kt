package eu.kanade.tachiyomi.domain.browse

import eu.kanade.tachiyomi.core.domain.MediaKind

/** Port of J2K's `SourcePresenter` list: the Browse sections, from every installed catalogue source. */
object BrowseSourceListBuilder {
    private const val ALL_LANGUAGES = "all"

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

        val shown =
            enabled
                .filter { contentType.matches(it.kind) && it.matches(query) }
                .sortedWith(compareBy(languageOrder) { it.language })

        val pinned =
            shown
                .filter { it.id.toString() in settings.pinnedIds }
                .map { row(source = it, settings = settings, isOutsideLanguageSection = true) }

        // J2K looks the last used source up among all sources: hidden ones and disabled languages still show.
        val lastUsed =
            sources
                .find { it.id == settings.lastUsedId }
                ?.takeIf { source ->
                    contentType.matches(source.kind) &&
                        source.id.toString() !in settings.pinnedIds &&
                        (settings.isShowingNsfw || !source.isNsfw) &&
                        source.matches(query)
                }

        val lastUsedRow = lastUsed?.let { row(source = it, settings = settings, isOutsideLanguageSection = true) }

        val groups =
            buildList {
                if (pinned.isNotEmpty()) add(BrowseSourceGroup(BrowseSection.Pinned, pinned))
                if (lastUsedRow != null) add(BrowseSourceGroup(BrowseSection.LastUsed, listOf(lastUsedRow)))

                when (settings.grouping) {
                    BrowseGrouping.LANGUAGE -> addAll(languageGroups(sources = shown, settings = settings))
                    BrowseGrouping.REPOSITORY -> addAll(repositoryGroups(sources = shown, settings = settings))
                }
            }

        return BrowseSourceList(groups = groups, isShowingContentTypeFilter = isShowingContentTypeFilter)
    }

    /**
     * J2K's `Source.includeLangInName`, used where a row is outside its language section. Local returns false: J2K
     * returns true for it, but Local's `toString()` is its bare name.
     */
    fun isShowingLanguage(
        source: BrowseSource,
        enabledLanguages: Set<String>,
    ): Boolean {
        if (source.isLocal) return false

        val isMultilingual = enabledLanguages.count { it != ALL_LANGUAGES } > 1
        val isMultilingualAllExtension = isMultilingual && source.extensionLanguage == ALL_LANGUAGES
        val isAllAmongOthers = source.language == ALL_LANGUAGES && !source.isExtensionAllOnly

        return isMultilingualAllExtension || isAllAmongOthers || source.language !in enabledLanguages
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

    private fun languageGroups(
        sources: List<BrowseSource>,
        settings: BrowseSourcesSettings,
    ): List<BrowseSourceGroup> =
        sources
            .groupBy { it.language }
            .map { (language, members) ->
                BrowseSourceGroup(
                    section = BrowseSection.Language(language),
                    rows = members.map { row(source = it, settings = settings, isOutsideLanguageSection = false) },
                )
            }

    private fun repositoryGroups(
        sources: List<BrowseSource>,
        settings: BrowseSourcesSettings,
    ): List<BrowseSourceGroup> =
        sources
            .groupBy { if (it.isLocal) BrowseSection.Local else BrowseSection.Repository(it.repository) }
            .toSortedMap(repositoryOrder)
            .map { (section, members) ->
                BrowseSourceGroup(
                    section = section,
                    rows = members.map { row(source = it, settings = settings, isOutsideLanguageSection = true) },
                )
            }

    private fun row(
        source: BrowseSource,
        settings: BrowseSourcesSettings,
        isOutsideLanguageSection: Boolean,
    ): BrowseSourceRow =
        BrowseSourceRow(
            source = source,
            isPinned = source.id.toString() in settings.pinnedIds,
            isShowingLanguage = isOutsideLanguageSection && isShowingLanguage(source, settings.enabledLanguages),
        )

    private fun BrowseSource.matches(query: String): Boolean =
        query.isEmpty() || name.contains(query, ignoreCase = true)
}
