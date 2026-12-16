package eu.kanade.tachiyomi.core.data.legacy

internal fun mapLegacyMemberships(
    rows: List<LegacyRow>,
    accumulator: LegacyImportAccumulator,
) {
    for (row in rows) {
        val membershipId = row.requireLong("_id")
        val mangaId = row.requireLong("manga_id")
        val categoryId = row.requireLong("category_id")
        val work = accumulator.worksByLegacyId[mangaId]
        val categoryKey = accumulator.categoryKeysByLegacyId[categoryId]
        val location =
            if (work == null) {
                "mangas_categories $membershipId"
            } else {
                "work ${work.work.key.sourceId}:${work.work.key.path} category $categoryId"
            }

        val reason =
            when {
                work == null -> {
                    "missing work $mangaId for category membership"
                }

                categoryKey == null -> {
                    "missing category $categoryId for category membership"
                }

                categoryKey.kind != work.work.kind -> {
                    "category kind ${categoryKey.kind} differs from work kind ${work.work.kind}"
                }

                categoryKey in work.categoryKeys -> {
                    "duplicate category membership"
                }

                else -> {
                    null
                }
            }

        if (reason != null) {
            accumulator.issue(location = location, reason = reason)
        } else {
            val entryWork = checkNotNull(work)
            val key = checkNotNull(categoryKey)

            entryWork.categoryKeys += key
        }
    }
}
