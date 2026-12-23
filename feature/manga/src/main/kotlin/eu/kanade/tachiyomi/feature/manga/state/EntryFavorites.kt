package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.MembershipSnapshot
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.preferences.LibraryPreferences
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.categoryTree

private const val MAX_DEPTH = 4

/** J2K's favorite button (`addOrRemoveToFavorites`): the default category setting decides where an added work goes. */
internal class EntryFavorites(
    private val editing: LibraryEditingRepository,
    private val categories: CategoryRepository,
    private val preferences: LibraryPreferences,
) {
    private var removed: MembershipSnapshot? = null

    /** Adds or removes [work]; returns what the screen shows next, such as the category sheet. */
    suspend fun toggle(work: Work): EntryEvent? =
        if (work.isFavorite) {
            removed = editing.bulk.removeWorks(setOf(work.key))
            EntryEvent.MessageRaised(EntryMessage.RemovedFromLibrary)
        } else {
            add(work)
        }

    /** Adds [work] to [names], or for a work already in the library makes [names] its only categories. */
    suspend fun addTo(
        work: Work,
        names: Set<String>,
    ) {
        if (work.isFavorite) {
            val all = categories.getLibraryCategories(work.kind).mapTo(mutableSetOf()) { category -> category.name }

            editing.bulk.setWorksCategories(
                keys = setOf(work.key),
                added = names.toCategoryKeys(work),
                removed = (all - names).toCategoryKeys(work),
            )
        } else {
            editing.addToLibrary(work = work, categories = names.toCategoryKeys(work).toList())
        }
    }

    /**
     * J2K's category sheet opened by hand: the work's categories ticked, or none for a work not yet added. Without
     * categories there is nothing to pick, so a work not yet added is added as the button's tap would.
     */
    suspend fun editPick(work: Work): EntryEvent? {
        val listed = categories.getLibraryCategories(work.kind)
        val available = listed.map { category -> category.name }
        val held = if (work.isFavorite) categories.getWorkCategoryNames(work.key).toSet() else emptySet()

        return when {
            available.isNotEmpty() -> {
                EntryEvent.CategoryPickOpened(
                    EntryCategoryPick(
                        names = available,
                        selected = held,
                        isEdit = work.isFavorite,
                        depths = depthsOf(listed),
                    ),
                )
            }

            work.isFavorite -> {
                null
            }

            else -> {
                add(work)
            }
        }
    }

    /** J2K's "New category" on the sheet, saved at once for the work's kind. */
    suspend fun create(
        work: Work,
        name: String,
    ): EntryEvent? {
        editing.createCategory(name = name, kind = work.kind)

        return null
    }

    suspend fun undoRemoval(): EntryEvent? {
        removed?.let { snapshot -> editing.bulk.restoreWorks(snapshot) }
        removed = null

        return null
    }

    private fun depthsOf(listed: List<LibraryCategory>): Map<String, Int> =
        categoryTree(
            items = listed,
            name = { category -> category.name },
            parentName = { category -> category.parentName },
        ).filter { node -> node.depth > 0 }
            .associate { node -> node.item.name to node.depth.coerceAtMost(MAX_DEPTH) }

    private fun Set<String>.toCategoryKeys(work: Work): Set<CategoryKey> =
        mapTo(mutableSetOf()) { name -> CategoryKey(kind = work.kind, name = name) }

    // The setting holds a category id, 0 for the default category, or a negative value to ask. J2K's "last used"
    // choice remembers categories only within one run, so here it asks as "always ask" does.
    private suspend fun add(work: Work): EntryEvent? {
        val available = categories.getLibraryCategories(work.kind)
        val defaultId = preferences.defaultCategory().get()
        val default = available.find { category -> category.id == defaultId.toLong() }

        return when {
            default != null -> {
                addTo(work = work, names = setOf(default.name))
                null
            }

            defaultId == 0 || available.isEmpty() -> {
                addTo(work = work, names = emptySet())
                null
            }

            else -> {
                EntryEvent.CategoryPickOpened(
                    EntryCategoryPick(
                        names = available.map { category -> category.name },
                        depths = depthsOf(available),
                    ),
                )
            }
        }
    }
}
