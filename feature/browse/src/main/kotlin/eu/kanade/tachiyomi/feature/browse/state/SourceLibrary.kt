package eu.kanade.tachiyomi.feature.browse.state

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
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.library.LibraryTitles
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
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
     * Adds [item] to the default category; returns the kind's category names instead when the setting asks for them.
     * The setting holds a category id, 0 for the default category, or a negative value to ask. J2K's "last used"
     * choice remembers categories only within one run, so here it asks as "always ask" does.
     */
    suspend fun add(item: CatalogItem): List<String>? {
        val available = categories.getLibraryCategories(item.kind)
        val defaultId = preferences.defaultCategory().get()
        val default = available.find { category -> category.id == defaultId.toLong() }

        return when {
            default != null -> {
                addTo(item = item, names = setOf(default.name))
                null
            }

            defaultId == 0 || available.isEmpty() -> {
                addTo(item = item, names = emptySet())
                null
            }

            else -> {
                available.map { category -> category.name }
            }
        }
    }

    /** Adds [item] to the categories called [names]; one that the user has just named is made first. */
    suspend fun addTo(
        item: CatalogItem,
        names: Set<String>,
    ) {
        val existing = categories.getLibraryCategories(item.kind).mapTo(mutableSetOf()) { category -> category.name }

        (names - existing).forEach { name -> editing.createCategory(name = name, kind = item.kind) }
        remember(item)
        editing.addToLibrary(
            work = Work(key = item.key, title = item.title, kind = item.kind, isFavorite = false),
            categories = names.map { name -> CategoryKey(kind = item.kind, name = name) },
        )
    }

    /** Removes [key] from the library; the snapshot puts it back with its categories. */
    suspend fun remove(key: WorkKey): MembershipSnapshot = editing.bulk.removeWorks(setOf(key))

    /** J2K's `confirmDeletion`: the files of a removed work go with it. */
    fun deleteRemovedDownloads(key: WorkKey) {
        downloads.deleteRemoved(key)
    }

    suspend fun restore(snapshot: MembershipSnapshot) {
        editing.bulk.restoreWorks(snapshot)
    }

    private fun CatalogItem.toBrowsedWork(): BrowsedWork =
        BrowsedWork(key = key, title = title, kind = kind, thumbnailUrl = thumbnailUrl, memo = memo)
}
