package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Suppress("TooManyFunctions") // One entry point per library edit.
class LibraryEditingRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
    workFiles: WorkFiles? = null,
) {
    private val queries: LibraryQueries = database.libraryQueries
    private val categoryEditor = CategoryEditor(queries)
    private val membershipEditor = MembershipEditor(queries)
    private val browsedWorkWriter = BrowsedWorkWriter(queries)

    /** The library selection's bulk edits, each returning what it changed so it can be undone. */
    val bulk = LibraryBulkEditing(queries = queries, ioDispatcher = ioDispatcher)

    /** The categories as the library shows them, manga and novels together. */
    val shared = SharedCategoryEditing(queries = queries, ioDispatcher = ioDispatcher)

    /** The user's edits of a work's metadata and cover over what the source gives. */
    val custom = WorkCustomEditing(queries = queries, ioDispatcher = ioDispatcher, files = workFiles)

    /** Repairs of a work's stored kind, such as a local book saved as a manga. */
    val kinds = WorkKindEditing(queries = queries, ioDispatcher = ioDispatcher)

    /** The details screen's per-work chapter sort, filters and scanlator choices. */
    val chapterSettings = WorkChapterSettings(queries = queries, ioDispatcher = ioDispatcher)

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

    suspend fun setCategoryDetails(
        key: CategoryKey,
        details: CategoryDetails,
    ): Boolean =
        withContext(ioDispatcher) {
            categoryEditor.setCategoryDetails(key = key, details = details)
        }

    /** Deletes the category and returns it whole for [restoreCategory], or null when it is missing. */
    suspend fun removeCategory(key: CategoryKey): RemovedCategory? =
        withContext(ioDispatcher) {
            categoryEditor.removeCategory(key)
        }

    suspend fun restoreCategory(removed: RemovedCategory): Boolean =
        withContext(ioDispatcher) {
            categoryEditor.restoreCategory(removed)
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

    /** Stores works shown while browsing a source, outside the library; library works keep their own data. */
    suspend fun storeBrowsedWorks(works: List<BrowsedWork>): Unit =
        withContext(ioDispatcher) {
            browsedWorkWriter.store(works)
        }

    suspend fun removeFromLibrary(key: WorkKey): Boolean =
        withContext(ioDispatcher) {
            membershipEditor.removeFromLibrary(key)
        }

    suspend fun updateWorkMetadata(
        key: WorkKey,
        metadata: WorkMetadata,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val existing = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (existing == null) {
                    false
                } else {
                    queries.updateWorkMetadata(
                        artist = metadata.artist,
                        author = metadata.author,
                        description = metadata.description,
                        status = metadata.status.toLong(),
                        thumbnail_url = metadata.thumbnailUrl,
                        date_added = metadata.dateAdded,
                        chapter_flags = metadata.chapterFlags.toLong(),
                        viewer_flags = metadata.viewerFlags.toLong(),
                        last_update = metadata.lastUpdate,
                        initialized = metadata.isInitialized,
                        hide_title = metadata.isTitleHidden,
                        filtered_scanlators = metadata.filteredScanlators,
                        scanlator_priority = metadata.scanlatorPriority,
                        smart_merge_mode = metadata.smartMergeMode.toLong(),
                        preferred_tracker = metadata.preferredTracker.toLong(),
                        update_strategy = metadata.updateStrategy.toLong(),
                        memo = metadata.memo,
                        content_type_locked = metadata.isContentTypeLocked,
                        id = existing.id,
                    )
                    queries.deleteWorkGenres(existing.id)

                    for ((index, genre) in metadata.genres.withIndex()) {
                        queries.insertWorkGenre(
                            work_id = existing.id,
                            position = index.toLong(),
                            name = genre,
                        )
                    }

                    true
                }
            }
        }

    suspend fun setContentTypeLocked(
        key: WorkKey,
        locked: Boolean,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val existing = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (existing == null) {
                    false
                } else {
                    queries.updateWorkContentTypeLocked(
                        content_type_locked = locked,
                        id = existing.id,
                    )
                    true
                }
            }
        }
}
