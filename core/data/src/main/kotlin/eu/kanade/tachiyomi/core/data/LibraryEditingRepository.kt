package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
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
    private val queries: LibraryQueries = database.libraryQueries
    private val categoryEditor = CategoryEditor(queries)
    private val membershipEditor = MembershipEditor(queries)
    private val readMarker = ReadMarker(queries)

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

    /** Marks every chapter of [keys] read or unread; the result undoes it through [restoreChapterReads]. */
    suspend fun setWorksRead(
        keys: Collection<WorkKey>,
        read: Boolean,
    ): List<ChapterReadMark> =
        withContext(ioDispatcher) {
            readMarker.markWorks(keys = keys, read = read)
        }

    suspend fun restoreChapterReads(marks: List<ChapterReadMark>) {
        withContext(ioDispatcher) {
            readMarker.restore(marks)
        }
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
