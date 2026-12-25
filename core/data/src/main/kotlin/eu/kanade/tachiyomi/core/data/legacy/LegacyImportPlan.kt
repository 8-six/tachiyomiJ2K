package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.RestoreIssue
import eu.kanade.tachiyomi.core.data.SearchMetadataRecord

internal data class LegacyImportPlan(
    val version: Int,
    val state: LibraryState,
    val categoryKeysByLegacyId: Map<Long, CategoryKey>,
    val searchMetadata: List<SearchMetadataRecord>,
    val omittedPluginStorageEntries: Int,
    val ignored: List<RestoreIssue>,
    val limitations: List<LegacyImportLimitation>,
)
