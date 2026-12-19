package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.browse.BrowseSourcesSettings
import eu.kanade.tachiyomi.domain.browse.SourceContentType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The J2K preferences the Browse list reads, taken together so one change rebuilds once. */
internal fun Preferences.browseSettings(): Flow<BrowseSourcesSettings> =
    combine(
        flow = enabledLanguages().changes(),
        flow2 = hiddenSources().changes(),
        flow3 = pinnedCatalogues().changes(),
        flow4 = showNsfwSources().changes(),
        flow5 =
            combine(
                flow = sourceContentType().changes(),
                flow2 = lastUsedCatalogueSource().changes(),
            ) { contentType, lastUsed -> LastUsedAndType(contentType = contentType, lastUsedId = lastUsed) },
    ) { languages, hidden, pinned, isShowingNsfw, typeAndLastUsed ->
        BrowseSourcesSettings(
            enabledLanguages = languages,
            hiddenIds = hidden,
            pinnedIds = pinned,
            isShowingNsfw = isShowingNsfw,
            contentType = SourceContentType.fromPreference(typeAndLastUsed.contentType),
            lastUsedId = typeAndLastUsed.lastUsedId,
        )
    }

private data class LastUsedAndType(
    val contentType: Int,
    val lastUsedId: Long,
)
