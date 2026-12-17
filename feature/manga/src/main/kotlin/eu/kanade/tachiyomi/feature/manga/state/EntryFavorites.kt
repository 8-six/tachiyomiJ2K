package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.MembershipSnapshot
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.preferences.LibraryPreferences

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

    suspend fun addTo(
        work: Work,
        names: Set<String>,
    ) {
        editing.addToLibrary(work = work, categories = names.map { name -> CategoryKey(kind = work.kind, name = name) })
    }

    suspend fun undoRemoval() {
        removed?.let { snapshot -> editing.bulk.restoreWorks(snapshot) }
        removed = null
    }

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
                EntryEvent.CategoryPickOpened(EntryCategoryPick(names = available.map { category -> category.name }))
            }
        }
    }
}
