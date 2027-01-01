package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.ui.state.ToggleableState
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.BrowsedWork
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.MembershipSnapshot
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.ui.components.CategoryChange
import eu.kanade.tachiyomi.core.ui.components.CategoryPick
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryTitles
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * The library as the browse screen changes it: J2K's `addOrRemoveToFavorites` with its default category setting, and
 * `networkToLocalManga`, which stores a work before its details open.
 */
@Inject
class SourceLibrary(
    private val library: LibraryRepository,
    private val editing: LibraryEditingRepository,
    private val categories: CategoryRepository,
    private val preferences: Preferences,
    private val downloads: BrowseDownloads,
) {
    /** The library works of [sourceId]. */
    fun keys(sourceId: Long): Flow<Set<WorkKey>> =
        library
            .getLibraryStream()
            .map { works -> works.mapNotNullTo(mutableSetOf()) { work -> work.key.takeIf { it.sourceId == sourceId } } }
            .distinctUntilChanged()

    /** The library works of every source, for a global search. */
    fun keys(): Flow<Set<WorkKey>> =
        library
            .getLibraryStream()
            .map { works -> works.mapTo(mutableSetOf()) { work -> work.key } }
            .distinctUntilChanged()

    /** The library's titles, to badge results that are in the library from another source. */
    fun titles(): Flow<LibraryTitles> = library.getLibraryStream().map { works -> LibraryTitles(works) }

    /** Stores [item] outside the library, so its details screen finds it. */
    suspend fun remember(item: CatalogItem) {
        editing.storeBrowsedWorks(listOf(item.toBrowsedWork()))
    }

    /**
     * Adds [items] to the default category; returns their kinds' categories instead when the setting asks for them.
     * The setting holds a category id, 0 for the default category, or a negative value to ask. J2K's "last used"
     * choice remembers categories only within one run, so here it asks as "always ask" does.
     */
    suspend fun add(items: List<CatalogItem>): List<CategoryPick>? {
        val available = categories.holding(items)
        val defaultId = preferences.defaultCategory().get()
        val default = available.find { category -> category.id == defaultId.toLong() }

        return when {
            default != null -> {
                addTo(items = items, names = setOf(default.name))
                null
            }

            defaultId == 0 || available.isEmpty() -> {
                addTo(items = items, names = emptySet())
                null
            }

            else -> {
                available.map { category -> CategoryPick(category.name) }.distinct()
            }
        }
    }

    /** Adds [items] to the categories called [names]; one that the user has just named is made first. */
    suspend fun addTo(
        items: List<CatalogItem>,
        names: Set<String>,
    ) {
        items.groupBy { item -> item.kind }.forEach { (kind, works) ->
            val existing = categories.getLibraryCategories(kind).mapTo(mutableSetOf()) { category -> category.name }

            (names - existing).forEach { name -> editing.createCategory(name = name, kind = kind) }
            editing.storeBrowsedWorks(works.map { item -> item.toBrowsedWork() })
            works.forEach { item ->
                editing.addToLibrary(
                    work = Work(key = item.key, title = item.title, kind = kind, isFavorite = false),
                    categories = names.map { name -> CategoryKey(kind = kind, name = name) },
                )
            }
        }
    }

    /** The categories of the kinds of [items], each checked by how many of them it holds. */
    suspend fun categoryPicks(items: List<CatalogItem>): List<CategoryPick> {
        val held = items.map { item -> categories.getWorkCategoryNames(item.key).toSet() }

        return categories.holding(items).mapTo(mutableSetOf()) { category -> category.name }.map { name ->
            CategoryPick(
                name = name,
                state =
                    when (held.count { names -> name in names }) {
                        0 -> ToggleableState.Off
                        items.size -> ToggleableState.On
                        else -> ToggleableState.Indeterminate
                    },
            )
        }
    }

    /** Puts [change] on the library works of [items]; the others come into the library when they get a category. */
    suspend fun setCategories(
        items: List<CatalogItem>,
        change: CategoryChange,
    ) {
        val inLibrary = keys().first()
        val (held, new) = items.partition { item -> item.key in inLibrary }

        if (held.isNotEmpty()) {
            editing.shared.assign(
                keys = held.map { item -> item.key },
                added = change.added,
                removed = change.removed,
            )
        }

        if (new.isNotEmpty() && change.added.isNotEmpty()) addTo(items = new, names = change.added)
    }

    /** Removes [keys] from the library; the snapshot puts them back with their categories. */
    suspend fun remove(keys: Set<WorkKey>): MembershipSnapshot = editing.bulk.removeWorks(keys)

    /** J2K's `confirmDeletion`: the files of the removed works go with them. */
    fun deleteRemovedDownloads(keys: Set<WorkKey>) {
        keys.forEach { key -> downloads.deleteRemoved(key) }
    }

    suspend fun restore(snapshot: MembershipSnapshot) {
        editing.bulk.restoreWorks(snapshot)
    }
}

private suspend fun CategoryRepository.holding(items: List<CatalogItem>): List<LibraryCategory> =
    items.mapTo(mutableSetOf()) { item -> item.kind }.flatMap { kind -> getLibraryCategories(kind) }

private fun CatalogItem.toBrowsedWork(): BrowsedWork =
    BrowsedWork(key = key, title = title, kind = kind, thumbnailUrl = thumbnailUrl, memo = memo)
