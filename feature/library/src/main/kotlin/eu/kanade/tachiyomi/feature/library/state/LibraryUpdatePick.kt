package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.WorkKey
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
