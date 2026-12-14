package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.Category as CategoryRow

internal fun LibraryQueries.findCategory(key: CategoryKey): CategoryRow? {
    if (key.name.isBlank()) return null

    return categoryByNameKind(name = key.name, kind = key.kind.name).executeAsOneOrNull()
}
