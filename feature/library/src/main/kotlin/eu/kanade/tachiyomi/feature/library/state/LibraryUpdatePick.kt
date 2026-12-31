package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest

/** What a pull or a header's refresh updates; [name] is what the snackbar names, null for the whole library. */
internal data class LibraryUpdatePick(
    val request: LibraryUpdateRequest,
    val name: String?,
)

/** J2K's pull: the shown category, or the whole library while every category shows. */
internal fun LibraryUiState.pulledUpdate(): LibraryUpdatePick {
    val categoryId = if (isOneCategoryShown()) categorySwitcher?.currentId ?: selectedCategoryId else null
    val tab = categories.firstOrNull { category -> category.id == categoryId }

    val section = sections.singleOrNull()?.takeIf { categorySwitcher?.currentId == UNCATEGORIZED_CATEGORY_ID }

    // The default category has no tab: its works are what it updates.
    if (section != null && section.entries.isNotEmpty()) {
        return LibraryUpdatePick(request = LibraryUpdateRequest(keys = section.keys().toSet()), name = null)
    }

    return if (tab == null) {
        LibraryUpdatePick(request = LibraryUpdateRequest(), name = null)
    } else {
        categoryUpdate(ids = tab.ids, name = tab.name, keys = sections.flatMap { section -> section.keys() })
    }
}

/** The categories with the rows [ids]; null when they are gone. */
internal fun LibraryUiState.categoriesUpdate(ids: Set<Long>): LibraryUpdatePick? {
    val names = categories.filter { category -> category.ids.any { id -> id in ids } }.map { category -> category.name }

    return if (names.isEmpty()) {
        null
    } else {
        LibraryUpdatePick(request = LibraryUpdateRequest(categoryIds = ids), name = names.joinToString())
    }
}

/** The works of the categories with the rows [ids], those out of sight too. */
internal fun LibraryUiState.keysIn(ids: Set<Long>): Set<WorkKey> =
    content
        ?.entries
        .orEmpty()
        .filter { entry -> entry.isIn(ids) }
        .mapTo(mutableSetOf()) { entry -> entry.key }

/** How many works have no category but the ones with the rows [ids]. */
internal fun LibraryUiState.strandedBy(ids: Set<Long>): Int {
    val kept =
        content
            ?.entries
            .orEmpty()
            .filterNot { entry -> entry.isIn(ids) }
            .mapTo(mutableSetOf()) { entry -> entry.key }

    return (keysIn(ids) - kept).size
}

private fun LibraryEntry.isIn(ids: Set<Long>): Boolean =
    details.category
        ?.ids
        .orEmpty()
        .any { id -> id in ids }

/**
 * J2K's header refresh: a stored category by its id, any other group by the works it shows, as J2K passes a
 * dynamic category's manga. Null for the single "All" section, which has no button.
 */
internal fun LibraryUiState.sectionUpdate(
    key: LibraryGroupKey,
    name: String,
): LibraryUpdatePick? {
    val section = sections.firstOrNull { shown -> shown.key == key } ?: return null

    return when (key) {
        LibraryGroupKey.All -> {
            null
        }

        is LibraryGroupKey.Category -> {
            categoryUpdate(ids = key.category?.ids.orEmpty(), name = name, keys = section.keys())
        }

        is LibraryGroupKey.Tag,
        is LibraryGroupKey.Source,
        is LibraryGroupKey.Publication,
        is LibraryGroupKey.Tracking,
        is LibraryGroupKey.Author,
        is LibraryGroupKey.Language,
        is LibraryGroupKey.Kind,
        -> {
            LibraryUpdatePick(request = LibraryUpdateRequest(keys = section.keys().toSet()), name = name)
        }
    }
}

// The default category has no row, so it goes by its works.
private fun categoryUpdate(
    ids: Set<Long>,
    name: String,
    keys: List<WorkKey>,
): LibraryUpdatePick {
    val request =
        if (ids.isEmpty()) LibraryUpdateRequest(keys = keys.toSet()) else LibraryUpdateRequest(categoryIds = ids)

    return LibraryUpdatePick(request = request, name = name)
}

private fun LibrarySection.keys(): List<WorkKey> = entries.map { entry -> entry.key }
