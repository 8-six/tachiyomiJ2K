package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.RestoreIssue

data class LegacyImportReport(
    val version: Int,
    val works: Int,
    val categories: Int,
    val chapters: Int,
    val history: Int,
    val tracks: Int,
    val highlights: Int,
    val mergedMembers: Int,
    val searchMetadata: Int,
    val omittedPluginStorageEntries: Int,
    val ignored: List<RestoreIssue>,
    val limitations: List<LegacyImportLimitation>,
    /**
     * The new number of each J2K category, for the settings that name categories by it. Null once the library already
     * had categories: the settings may name those by now.
     */
    val categoryIds: Map<Long, Long>? = null,
)
