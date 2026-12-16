package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.CategoryKey

internal fun mapLegacyCategoryOrders(
    catalog: LegacyCategoryCatalog,
    accumulator: LegacyImportAccumulator,
) {
    for ((categoryId, orderedMangaIds) in catalog.manualOrdersByLegacyId) {
        placeCategoryOrder(
            categoryKey = catalog.keysByLegacyId.getValue(categoryId),
            orderedMangaIds = orderedMangaIds,
            accumulator = accumulator,
        )
    }
}

private fun placeCategoryOrder(
    categoryKey: CategoryKey,
    orderedMangaIds: List<Long>,
    accumulator: LegacyImportAccumulator,
) {
    val lastIndexByMangaId =
        orderedMangaIds.withIndex().associate { (index, mangaId) -> mangaId to index }

    val orderedByLastOccurrence = lastIndexByMangaId.entries.sortedBy { (_, index) -> index }
    var position = 0

    for ((mangaId, _) in orderedByLastOccurrence) {
        val entry = accumulator.worksByLegacyId[mangaId]

        if (entry != null && categoryKey in entry.categoryKeys) {
            entry.categoryPositions[categoryKey] = position
            position += 1
        }
    }
}
