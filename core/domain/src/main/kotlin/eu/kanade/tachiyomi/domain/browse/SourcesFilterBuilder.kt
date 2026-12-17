package eu.kanade.tachiyomi.domain.browse

/** Port of J2K's `SettingsSourcesController`. Local is not listed: J2K shows online sources only. */
object SourcesFilterBuilder {
    fun build(
        sources: List<BrowseSource>,
        settings: SourcesFilterSettings,
    ): List<SourcesFilterGroup> {
        val byLanguage = listed(sources, settings).groupBy { it.language }.toSortedMap()
        val query = settings.query.trim()
        val languages =
            byLanguage.keys.filter { it in settings.enabledLanguages } +
                byLanguage.keys.filterNot { it in settings.enabledLanguages }

        return languages.map { language ->
            val members = byLanguage.getValue(language)
            val isEnabled = language in settings.enabledLanguages

            SourcesFilterGroup(
                language = language,
                isEnabled = isEnabled,
                isAllChecked = members.none { it.isHidden(settings.hiddenIds) },
                isAllVisible = query.isEmpty(),
                rows =
                    if (isEnabled) {
                        sorted(sources = members, settings = settings)
                            .filter { it.matches(query) }
                            .map { SourcesFilterRow(source = it, isChecked = !it.isHidden(settings.hiddenIds)) }
                    } else {
                        emptyList()
                    },
            )
        }
    }

    fun toggleLanguage(
        enabledLanguages: Set<String>,
        language: String,
        isEnabled: Boolean,
    ): Set<String> = if (isEnabled) enabledLanguages + language else enabledLanguages - language

    /** The "All sources" checkbox of [language]: every source of it, whatever the query. */
    fun toggleLanguageSources(
        sources: List<BrowseSource>,
        settings: SourcesFilterSettings,
        language: String,
        isChecked: Boolean,
    ): Set<String> {
        val ids = listed(sources, settings).filter { it.language == language }.map { it.id.toString() }.toSet()

        return if (isChecked) settings.hiddenIds - ids else settings.hiddenIds + ids
    }

    /** Enable or disable all: only sources of enabled languages that match the query. */
    fun toggleAll(
        sources: List<BrowseSource>,
        settings: SourcesFilterSettings,
        isEnabled: Boolean,
    ): SourcesToggleResult {
        val query = settings.query.trim()
        val ids =
            listed(sources, settings)
                .filter { it.language in settings.enabledLanguages && it.matches(query) }
                .map { it.id.toString() }
                .toSet()

        return SourcesToggleResult(
            hiddenIds = if (isEnabled) settings.hiddenIds - ids else settings.hiddenIds + ids,
            count = ids.size,
        )
    }

    private fun listed(
        sources: List<BrowseSource>,
        settings: SourcesFilterSettings,
    ): List<BrowseSource> = sources.filter { !it.isLocal && (settings.isShowingNsfw || !it.isNsfw) }

    private fun sorted(
        sources: List<BrowseSource>,
        settings: SourcesFilterSettings,
    ): List<BrowseSource> {
        val alphabetical = sources.sortedBy { it.name }

        return when (settings.sort) {
            SourcesSort.ALPHA -> alphabetical
            SourcesSort.ENABLED -> alphabetical.sortedBy { it.isHidden(settings.hiddenIds) }
        }
    }

    private fun BrowseSource.isHidden(hiddenIds: Set<String>): Boolean = id.toString() in hiddenIds

    private fun BrowseSource.matches(query: String): Boolean =
        query.isEmpty() || name.contains(query, ignoreCase = true)
}
