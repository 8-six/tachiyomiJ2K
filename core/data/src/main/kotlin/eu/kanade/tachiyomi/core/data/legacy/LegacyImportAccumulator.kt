package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.RestoreIssue
import eu.kanade.tachiyomi.core.data.SearchMetadataRecord
import eu.kanade.tachiyomi.core.domain.WorkKey

internal class LegacyImportAccumulator(
    val version: Int,
    val ignored: MutableList<RestoreIssue>,
    categories: List<CategoryRecord>,
    categoryKeysByLegacyId: Map<Long, CategoryKey>,
) {
    val categories: List<CategoryRecord> = categories
    val categoryKeysByLegacyId: Map<Long, CategoryKey> = categoryKeysByLegacyId
    val works: MutableList<LegacyWorkEntry> = mutableListOf()
    val worksByLegacyId: MutableMap<Long, LegacyWorkEntry> = mutableMapOf()
    val chaptersByLegacyId: MutableMap<Long, LegacyChapterReference> = mutableMapOf()
    val searchMetadata: MutableList<SearchMetadataRecord> = mutableListOf()
    val searchMetadataKeys: MutableSet<WorkKey> = mutableSetOf()
    val limitations: MutableList<LegacyImportLimitation> = mutableListOf()
    var omittedPluginStorageEntries: Int = 0
    private val workKeys: MutableSet<WorkKey> = mutableSetOf()

    fun hasWorkKey(key: WorkKey): Boolean = key in workKeys

    fun addWork(entry: LegacyWorkEntry) {
        works += entry
        worksByLegacyId[entry.legacyId] = entry
        workKeys += entry.work.key
    }

    fun issue(
        location: String,
        reason: String,
    ) {
        ignored += RestoreIssue(location = location, reason = reason)
    }

    fun buildPlan(): LegacyImportPlan =
        LegacyImportPlan(
            version = version,
            state = LibraryState(categories = categories, works = works.map(LegacyWorkEntry::toRecord)),
            categoryKeysByLegacyId = categoryKeysByLegacyId,
            searchMetadata = searchMetadata.toList(),
            omittedPluginStorageEntries = omittedPluginStorageEntries,
            ignored = ignored.toList(),
            limitations = limitations.toList(),
        )
}
