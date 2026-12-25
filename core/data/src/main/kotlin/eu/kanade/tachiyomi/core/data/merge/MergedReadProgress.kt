package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.core.database.Chapter
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.chapter.ChapterNumberRecognition

/**
 * J2K's MergeManager.importReadProgress, both ways: a chapter takes read, last page and bookmark from the chapter it
 * stands for, and is marked read when any chapter with the same recognised number was read. Nothing is ever marked
 * unread. The caller runs it in a transaction.
 */
internal class MergedReadProgress(
    private val queries: LibraryQueries,
) {
    /**
     * Carries what the members of the merged work [mergeId] read into its chapters, and the numbers in [readBefore],
     * which were read in the merge itself.
     */
    fun importInto(
        mergeId: Long,
        readBefore: Set<Double> = emptySet(),
    ) {
        val members =
            queries.mergedMembers(mergeId).executeAsList().mapNotNull { row ->
                queries.workByKey(source_id = row.member_source_id, path = row.member_path).executeAsOneOrNull()
            }

        val originals = mutableMapOf<String, Chapter>()

        for (member in members) {
            val key = WorkKey(sourceId = member.source_id, path = member.path)

            queries.chapters(member.id).executeAsList().forEach { chapter ->
                originals[MergedChapterPath.encode(key, chapter.path)] = chapter
            }
        }

        carry(
            workId = mergeId,
            originals = originals,
            readNumbers = readNumbers(originals.values) + readBefore,
        )
    }

    /** The numbers read in [work], from the names of the chapters stored without one. */
    fun readIn(work: Work): Set<Double> =
        queries
            .chapters(work.id)
            .executeAsList()
            .filter { chapter -> chapter.read }
            .mapNotNullTo(HashSet()) { chapter ->
                chapter.chapter_number
                    ?: ChapterNumberRecognition.recognize(chapterName = chapter.title, workTitle = work.title)
            }

    /** Carries what was read in the merged work [mergeId] back to its member [member], as it leaves the merge. */
    fun exportTo(
        mergeId: Long,
        member: Work,
    ) {
        val memberKey = WorkKey(sourceId = member.source_id, path = member.path)
        val merged = queries.chapters(mergeId).executeAsList()
        val originals = mutableMapOf<String, Chapter>()

        for (chapter in merged) {
            val origin = MergedChapterPath.decode(chapter.path)

            if (origin != null && origin.memberKey == memberKey) originals[origin.chapterPath] = chapter
        }

        carry(workId = member.id, originals = originals, readNumbers = readNumbers(merged))
    }

    private fun carry(
        workId: Long,
        originals: Map<String, Chapter>,
        readNumbers: Set<Double>,
    ) {
        for (chapter in queries.chapters(workId).executeAsList()) {
            val original = originals[chapter.path]
            val readOriginal = original?.takeIf { row -> row.read }
            val number = chapter.chapter_number
            val isNumberRead = number != null && number >= 0.0 && number in readNumbers

            if (!chapter.read && (readOriginal != null || isNumberRead)) {
                queries.saveProgress(
                    position = readOriginal?.position ?: chapter.position,
                    read = true,
                    work_id = workId,
                    path = chapter.path,
                )
            }

            if (!chapter.bookmarked && original?.bookmarked == true) {
                queries.setChapterBookmark(
                    bookmarked = true,
                    bookmark_color = original.bookmark_color,
                    work_id = workId,
                    path = chapter.path,
                )
            }
        }
    }

    private fun readNumbers(chapters: Collection<Chapter>): Set<Double> =
        chapters
            .filter { chapter -> chapter.read }
            .mapNotNull { chapter -> chapter.chapter_number?.takeIf { number -> number >= 0.0 } }
            .toSet()
}
