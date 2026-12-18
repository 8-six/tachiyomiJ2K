package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.domain.library.update.SourceChapter

object MergedChapters {
    /**
     * Combines the members' chapters into one list, newest first, as J2K's `MergedChapters.merge`.
     *
     * A chapter number belongs to the member checked first (lowest priority value) that has it; the same number from
     * the others is dropped. Every chapter of that number is kept from its owner, since a source may list one per
     * scanlator. Chapters without a number cannot be compared, so they only match by name.
     */
    fun merge(members: List<MergeMemberChapters>): List<SourceChapter> {
        val ordered = members.sortedBy { member -> member.priority }
        val owners = owners(ordered)
        val owned =
            ordered.withIndex().flatMap { (index, member) ->
                member.chapters
                    .filter { chapter -> owners[chapter.matchKey()] == index }
                    .map { chapter -> member.toMergedChapter(chapter) }
            }

        val (numbered, unnumbered) = owned.partition { chapter -> chapter.recognizedNumber() != null }

        // Stable, so chapters with the same number keep the order their source listed them in.
        return numbered.sortedByDescending { chapter -> chapter.chapterNumber } + unnumbered
    }

    private fun owners(ordered: List<MergeMemberChapters>): Map<Any, Int> {
        val owners = HashMap<Any, Int>()

        for ((index, member) in ordered.withIndex()) {
            member.chapters.forEach { chapter -> owners.putIfAbsent(chapter.matchKey(), index) }
        }

        return owners
    }

    // A number when the chapter has one, its normalized title otherwise; the two kinds never collide.
    private fun SourceChapter.matchKey(): Any = recognizedNumber() ?: title.trim().lowercase()

    private fun SourceChapter.recognizedNumber(): Double? = chapterNumber?.takeIf { number -> number >= 0 }

    private fun MergeMemberChapters.toMergedChapter(chapter: SourceChapter): SourceChapter =
        chapter.copy(
            path = MergedChapterPath.encode(memberKey = memberKey, chapterPath = chapter.path),
            // J2K shows the member's source when the chapter names no scanlator.
            scanlator = chapter.scanlator?.takeIf { scanlator -> scanlator.isNotBlank() } ?: sourceName,
        )
}
