package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.core.data.RestoreIssue

internal fun mapLegacyCategories(
    rows: List<LegacyRow>,
    version: Int,
    ignored: MutableList<RestoreIssue>,
): LegacyCategoryCatalog {
    val entries = mutableListOf<CategoryEntry>()
    val keysByLegacyId = mutableMapOf<Long, CategoryKey>()
    val seenKeys = mutableSetOf<CategoryKey>()

    for (row in rows) {
        val entry = mapLegacyCategory(row = row, version = version, ignored = ignored, seenKeys = seenKeys)

        if (entry != null) {
            keysByLegacyId[entry.legacyId] = entry.key
            entries += entry
        }
    }

    val entriesByLegacyId = entries.associateBy { entry -> entry.legacyId }
    val categories =
        entries.map { entry ->
            val parentName = resolveParent(entry, entriesByLegacyId, ignored)

            entry.record.copy(parentName = parentName)
        }

    val manualOrderEntries =
        entries.mapNotNull { entry ->
            entry.manualOrderIds?.let { manualOrderIds -> entry.legacyId to manualOrderIds }
        }

    val manualOrdersByLegacyId = manualOrderEntries.toMap()

    return LegacyCategoryCatalog(
        categories = categories,
        keysByLegacyId = keysByLegacyId,
        manualOrdersByLegacyId = manualOrdersByLegacyId,
    )
}

private fun mapLegacyCategory(
    row: LegacyRow,
    version: Int,
    ignored: MutableList<RestoreIssue>,
    seenKeys: MutableSet<CategoryKey>,
): CategoryEntry? {
    val legacyId = row.requireLong("_id")
    val name = row.requireText("name")
    val contentOrdinal = if (version >= 30) row.requireInt("content_type") else 0
    val kind = mediaKindFor(contentOrdinal)
    val key = kind?.let { CategoryKey(kind = it, name = name) }
    val location = if (key != null) "category ${key.kind}:$name" else "category $legacyId"
    val reason =
        when {
            name.isBlank() -> "empty category name"
            kind == null -> "unknown content type $contentOrdinal"
            !seenKeys.add(checkNotNull(key)) -> "duplicate category"
            else -> null
        }

    if (reason != null) {
        ignored += RestoreIssue(location = location, reason = reason)

        return null
    }

    val categoryKey = checkNotNull(key)
    val rawOrder = row.optionalText("manga_order")
    val (mangaSort, manualOrderIds) = parseMangaOrder(rawOrder)

    return CategoryEntry(
        legacyId = legacyId,
        key = categoryKey,
        parentId = row.requireLong("parent_id"),
        manualOrderIds = manualOrderIds,
        record =
            CategoryRecord(
                name = name,
                kind = categoryKey.kind,
                order = row.requireInt("sort"),
                flags = row.requireInt("flags"),
                mangaSort = mangaSort,
                parentName = null,
                trackerStatus = row.requireInt("tracker_status"),
                updateInterval = row.requireInt("update_interval"),
                dateAdded = row.requireLong("date_added"),
                dateModified = row.requireLong("date_modified"),
                updateLastRun = row.requireLong("update_last_run"),
            ),
    )
}

private fun parseMangaOrder(raw: String?): Pair<Char?, List<Long>?> =
    when {
        raw.isNullOrBlank() -> 'a' to null
        raw.first().isLetter() -> raw.first() to null
        else -> null to raw.split("/").mapNotNull { token -> token.toLongOrNull() }
    }

private fun resolveParent(
    entry: CategoryEntry,
    entriesByLegacyId: Map<Long, CategoryEntry>,
    ignored: MutableList<RestoreIssue>,
): String? {
    val parentId = entry.parentId
    val parent = entriesByLegacyId[parentId]
    val reason =
        when {
            parentId == 0L -> {
                null
            }

            parentId == entry.legacyId -> {
                "category cannot be its own parent"
            }

            parent == null -> {
                "missing parent category $parentId"
            }

            parent.key.kind != entry.key.kind -> {
                "parent category $parentId has different kind ${parent.key.kind}"
            }

            hasParentCycle(entry.legacyId, entriesByLegacyId) -> {
                "category parent cycle"
            }

            else -> {
                null
            }
        }

    if (reason != null) {
        ignored += RestoreIssue(location = "category ${entry.key.kind}:${entry.key.name}", reason = reason)
    }

    return if (reason == null && parentId != 0L && parent != null) parent.key.name else null
}

private fun hasParentCycle(
    startId: Long,
    entriesByLegacyId: Map<Long, CategoryEntry>,
): Boolean {
    val visited = mutableSetOf<Long>()
    var currentId: Long? = startId

    while (currentId != null) {
        if (!visited.add(currentId)) return true

        val parentId = entriesByLegacyId[currentId]?.parentId

        currentId =
            if (parentId == 0L) {
                null
            } else {
                parentId
            }
    }

    return false
}

private data class CategoryEntry(
    val legacyId: Long,
    val key: CategoryKey,
    val parentId: Long,
    val manualOrderIds: List<Long>?,
    val record: CategoryRecord,
)
