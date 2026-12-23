package eu.kanade.tachiyomi.domain.browse

import eu.kanade.tachiyomi.core.domain.MediaKind

/** The sources a global search asks, and whether the All | Manga | Novel row has a choice to make. */
data class GlobalSearchSources(
    val sources: List<BrowseSource>,
    val isShowingContentTypeFilter: Boolean,
) {
    companion object {
        /**
         * J2K's `GlobalSearchPresenter.getEnabledSources`: enabled languages, not hidden, by "(language) name"; only
         * the pinned ones with `only_search_pinned`, else the pinned ones first. Local is always enabled and NSFW
         * sources follow `show_nsfw_source` as in Browse; the content type follows Browse's row. A source category
         * asks its own sources, whatever is pinned.
         */
        fun pick(
            sources: List<BrowseSource>,
            settings: BrowseSourcesSettings,
            isPinnedOnly: Boolean,
        ): GlobalSearchSources {
            val isEnabled = { source: BrowseSource ->
                (source.language in settings.enabledLanguages || source.isLocal) &&
                    source.id.toString() !in settings.hiddenIds &&
                    (settings.isShowingNsfw || !source.isNsfw)
            }

            val enabled = sources.filter(isEnabled).sortedBy { source -> "(${source.language}) ${source.name}" }

            val isShowingContentTypeFilter =
                enabled.count { source -> source.kind == MediaKind.NOVEL } in
                    1 until enabled.size
            val contentType = if (isShowingContentTypeFilter) settings.contentType else SourceContentType.ALL
            val ofType = enabled.filter { source -> contentType.matches(source.kind) }
            val isPinned = { source: BrowseSource -> source.id.toString() in settings.pinnedIds }
            val categoryIds = settings.categoryIds
            val picked =
                when {
                    categoryIds != null -> ofType.filter { source -> source.id in categoryIds }
                    isPinnedOnly -> ofType.filter(isPinned)
                    else -> ofType.sortedBy { source -> !isPinned(source) }
                }

            return GlobalSearchSources(sources = picked, isShowingContentTypeFilter = isShowingContentTypeFilter)
        }

        /**
         * J2K's `extensionFilter`: the sources of one extension in the enabled languages, hidden or not. The pins, the
         * category and the content type do not apply.
         */
        fun ofExtension(
            sources: List<BrowseSource>,
            settings: BrowseSourcesSettings,
            extensionSourceIds: Set<Long>,
        ): GlobalSearchSources =
            GlobalSearchSources(
                sources =
                    sources
                        .sortedBy { source -> "(${source.language}) ${source.name}" }
                        .filter { source ->
                            source.id in extensionSourceIds && source.language in settings.enabledLanguages
                        },
                isShowingContentTypeFilter = false,
            )
    }
}
