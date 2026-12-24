package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import java.util.UUID

/** J2K's MergeManager.merge, as row writes; the caller runs it in a transaction. */
internal class MergedWorkWriter(
    private val queries: LibraryQueries,
) {
    /**
     * Adds [other] to the merge [base] is, or makes a new merged work that takes [base]'s place in the library: its
     * details, favourite, categories and tracking, with [base] as info member and [other] after it. Both members leave
     * the library. Returns null when the pair can't be merged.
     */
    fun merge(
        base: Work,
        other: Work,
    ): WorkKey? =
        when {
            !canMerge(base = base, other = other) -> {
                null
            }

            base.source_id == MERGED_SOURCE_ID -> {
                addMember(merge = base, other = other)
                WorkKey(sourceId = base.source_id, path = base.path)
            }

            else -> {
                createMerge(base = base, other = other)
            }
        }

    private fun canMerge(
        base: Work,
        other: Work,
    ): Boolean =
        base.id != other.id &&
            base.kind == other.kind &&
            base.source_id != LOCAL_SOURCE_ID &&
            other.source_id !in setOf(LOCAL_SOURCE_ID, MERGED_SOURCE_ID)

    private fun addMember(
        merge: Work,
        other: Work,
    ) {
        val members = queries.mergedMembers(merge.id).executeAsList()

        if (members.any { row -> row.member_source_id == other.source_id && row.member_path == other.path }) return

        queries.insertMergedMember(
            merge_id = merge.id,
            work_id = other.id,
            priority = (members.maxOfOrNull { row -> row.priority } ?: -1L) + 1L,
            is_info = false,
            get_chapter_updates = true,
        )
        queries.updateWorkFavorite(favorite = false, id = other.id)
    }

    private fun createMerge(
        base: Work,
        other: Work,
    ): WorkKey {
        val key = WorkKey(sourceId = MERGED_SOURCE_ID, path = "merged:${UUID.randomUUID()}")

        queries.insertWork(
            source_id = key.sourceId,
            path = key.path,
            title = base.title,
            kind = base.kind,
            favorite = base.favorite,
            artist = base.artist,
            author = base.author,
            description = base.description,
            status = base.status,
            thumbnail_url = base.thumbnail_url,
            date_added = base.date_added,
            chapter_flags = base.chapter_flags,
            viewer_flags = base.viewer_flags,
        )

        val merge = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne()

        queries.genresByWork(base.id).executeAsList().forEachIndexed { position, name ->
            queries.insertWorkGenre(work_id = merge.id, position = position.toLong(), name = name)
        }

        queries.categoriesByWork(base.id).executeAsList().forEach { category ->
            queries.insertWorkCategory(work_id = merge.id, category_id = category.id)
        }

        queries.copyTracking(fromId = base.id, toId = merge.id)
        copyCustomInfo(fromId = base.id, toId = merge.id)
        insertMember(mergeId = merge.id, member = base, priority = 0L, isInfo = true)
        insertMember(mergeId = merge.id, member = other, priority = 1L, isInfo = false)

        return key
    }

    // The merged work shows what the user edited on the work it replaces: title, details, genres and cover.
    private fun copyCustomInfo(
        fromId: Long,
        toId: Long,
    ) {
        queries.customInfoWithCoverByWork(fromId).executeAsOneOrNull()?.let { info ->
            queries.insertWorkCustomInfo(
                work_id = toId,
                title = info.title,
                artist = info.artist,
                author = info.author,
                description = info.description,
                status = info.status,
                genres_overridden = info.genres_overridden,
                cover = info.cover,
            )
        }

        queries.customGenresByWork(fromId).executeAsList().forEachIndexed { position, name ->
            queries.insertWorkCustomGenre(work_id = toId, position = position.toLong(), name = name)
        }
    }

    private fun insertMember(
        mergeId: Long,
        member: Work,
        priority: Long,
        isInfo: Boolean,
    ) {
        queries.insertMergedMember(
            merge_id = mergeId,
            work_id = member.id,
            priority = priority,
            is_info = isInfo,
            get_chapter_updates = true,
        )
        queries.updateWorkFavorite(favorite = false, id = member.id)
    }

    private companion object {
        // The local source's id; its works are files on the device, which J2K never merges.
        const val LOCAL_SOURCE_ID = 0L
    }
}
