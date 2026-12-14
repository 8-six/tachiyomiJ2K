package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class LibraryEditingRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val categoryEditor = CategoryEditor(database.libraryQueries)
    private val membershipEditor = MembershipEditor(database.libraryQueries)

    suspend fun createCategory(
        name: String,
        kind: MediaKind,
    ): Boolean =
        withContext(ioDispatcher) {
            categoryEditor.createCategory(name = name, kind = kind)
        }

    suspend fun renameCategory(
        key: CategoryKey,
        newName: String,
    ): Boolean =
        withContext(ioDispatcher) {
            categoryEditor.renameCategory(key = key, newName = newName)
        }

    suspend fun removeCategory(key: CategoryKey): Boolean =
        withContext(ioDispatcher) {
            categoryEditor.removeCategory(key)
        }

    suspend fun reorderCategories(
        kind: MediaKind,
        orderedNames: List<String>,
    ): Boolean =
        withContext(ioDispatcher) {
            categoryEditor.reorderCategories(kind = kind, orderedNames = orderedNames)
        }

    suspend fun moveWork(
        key: WorkKey,
        from: CategoryKey?,
        to: CategoryKey?,
    ): Boolean =
        withContext(ioDispatcher) {
            membershipEditor.moveWork(key = key, from = from, to = to)
        }

    suspend fun addToLibrary(
        work: Work,
        categories: List<CategoryKey> = emptyList(),
    ): Boolean =
        withContext(ioDispatcher) {
            membershipEditor.addToLibrary(work = work, categories = categories)
        }

    suspend fun removeFromLibrary(key: WorkKey): Boolean =
        withContext(ioDispatcher) {
            membershipEditor.removeFromLibrary(key)
        }
}
