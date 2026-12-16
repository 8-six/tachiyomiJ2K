package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRecord

internal data class LegacyCategoryCatalog(
    val categories: List<CategoryRecord>,
    val keysByLegacyId: Map<Long, CategoryKey>,
    val manualOrdersByLegacyId: Map<Long, List<Long>>,
)
