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
     * Carries what the members of the merged work [merge] read into its chapters, and the numbers in [readBefore],
     * which were read in the merge itself.
     */
    fun importInto(
        merge: Work,
        readBefore: Set<Double> = emptySet(),
    ) {
        val members =
            queries.mergedMembers(merge.id).executeAsList().mapNotNull { row ->
                queries.workByKey(source_id = row.member_source_id, path = row.member_path).executeAsOneOrNull()
            }

        val originals = mutableMapOf<String, Chapter>()
        val readNumbers = HashSet<Double>(readBefore)
        val memberTitles = HashMap<WorkKey, String>()

        for (member in members) {
            val key = WorkKey(sourceId = member.source_id, path = member.path)

            memberTitles[key] = member.title

            for (chapter in queries.chapters(member.id).executeAsList()) {
                originals[MergedChapterPath.encode(key, chapter.path)] = chapter

                if (chapter.read) {
                    val number = chapter.numberIn(member.title)?.takeIf { value -> value >= 0.0 }

                    if (number != null) readNumbers.add(number)
                }
            }
        }

        val titleOf = { chapter: Chapter ->
            val origin = MergedChapterPath.decode(chapter.path)

            origin?.let { decoded -> memberTitles[decoded.memberKey] } ?: merge.title
        }

        carry(
            workId = merge.id,
            titleOf = titleOf,
            originals = originals,
            readNumbers = readNumbers,
        )
    }

    /** The numbers read in [work], from the names of the chapters stored without one. */
    fun readIn(work: Work): Set<Double> =
        readNumbers(
            chapters = queries.chapters(work.id).executeAsList(),
            titleOf = { _ -> work.title },
        )

    /** Carries what was read in the merged work [merge] back to its member [member], as it leaves the merge. */
    fun exportTo(
        merge: Work,
        member: Work,
    ) {
        val memberKey = WorkKey(sourceId = member.source_id, path = member.path)
        val merged = queries.chapters(merge.id).executeAsList()
        val originals = mutableMapOf<String, Chapter>()
        val memberTitles =
            queries
                .mergedMembers(merge.id)
                .executeAsList()
                .associate { row ->
                    WorkKey(sourceId = row.member_source_id, path = row.member_path) to row.member_title
                }

        for (chapter in merged) {
            val origin = MergedChapterPath.decode(chapter.path)

            if (origin != null && origin.memberKey == memberKey) originals[origin.chapterPath] = chapter
        }

        carry(
            workId = member.id,
            titleOf = { _ -> member.title },
            originals = originals,
            readNumbers =
                readNumbers(
                    chapters = merged,
                    titleOf = { chapter ->
                        MergedChapterPath
                            .decode(chapter.path)
                            ?.let { origin -> memberTitles[origin.memberKey] }
                            ?: merge.title
                    },
                ),
        )
    }

    private fun carry(
        workId: Long,
        titleOf: (Chapter) -> String,
        originals: Map<String, Chapter>,
        readNumbers: Set<Double>,
    ) {
        for (chapter in queries.chapters(workId).executeAsList()) {
            val original = originals[chapter.path]
            val readOriginal = original?.takeIf { row -> row.read }
            val number = chapter.numberIn(titleOf(chapter))?.takeIf { value -> value >= 0.0 }
            val isNumberRead = number != null && number in readNumbers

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

    private fun readNumbers(
        chapters: Collection<Chapter>,
        titleOf: (Chapter) -> String,
    ): Set<Double> =
        chapters
            .filter { chapter -> chapter.read }
            .mapNotNullTo(HashSet()) { chapter ->
                chapter.numberIn(titleOf(chapter))?.takeIf { number -> number >= 0.0 }
            }

    private fun Chapter.numberIn(workTitle: String): Double? =
        chapter_number
            ?: ChapterNumberRecognition.recognize(chapterName = title, workTitle = workTitle)
}
