package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition

internal object MigrationChapterMapper {
    fun map(
        source: List<Chapter>,
        destination: List<Chapter>,
        kind: MediaKind,
    ): MigrationChapterMapping {
        val destinationNumbers = destination.associate { it.path to parseNumber(it) }
        val byNumber = uniqueDestinationByNumber(destination, destinationNumbers)
        val byTitle = uniqueDestinationByTitle(destination, destinationNumbers)
        val assigned = mutableMapOf<String, MutableList<Chapter>>()
        val sourceToDestination = mutableMapOf<String, String>()

        for (chapter in source) {
            val number = parseNumber(chapter)
            val match =
                if (number != null) {
                    byNumber[number]
                } else {
                    byTitle[MigrationTitleNormalizer.normalizeTitle(chapter.title)]
                } ?: continue

            assigned.getOrPut(match.path) { mutableListOf() }.add(chapter)
            sourceToDestination[chapter.path] = match.path
        }

        val maxReadNumber =
            source
                .filter { it.isRead }
                .mapNotNull { parseNumber(it) }
                .maxOrNull()
        val writes =
            destination.map { destinationChapter ->
                buildWrite(
                    destinationChapter = destinationChapter,
                    matched = assigned[destinationChapter.path].orEmpty(),
                    maxReadNumber = maxReadNumber,
                    kind = kind,
                )
            }

        return MigrationChapterMapping(writes = writes, sourceToDestination = sourceToDestination)
    }

    private fun uniqueDestinationByNumber(
        destination: List<Chapter>,
        numbers: Map<String, MigrationChapterNumber?>,
    ): Map<MigrationChapterNumber, Chapter> {
        val grouped = destination.groupBy { numbers[it.path] }
        val unique = mutableMapOf<MigrationChapterNumber, Chapter>()

        for ((number, chapters) in grouped) {
            if (number == null) continue

            // More than one looks alike: neither is safe to pick.
            if (chapters.size == 1) unique[number] = chapters.single()
        }

        return unique
    }

    private fun uniqueDestinationByTitle(
        destination: List<Chapter>,
        numbers: Map<String, MigrationChapterNumber?>,
    ): Map<String, Chapter> {
        val grouped =
            destination
                .filter { numbers[it.path] == null }
                .groupBy { MigrationTitleNormalizer.normalizeTitle(it.title) }

        val unique = mutableMapOf<String, Chapter>()

        for ((title, chapters) in grouped) {
            // More than one looks alike: neither is safe to pick.
            if (chapters.size == 1) unique[title] = chapters.single()
        }

        return unique
    }

    private fun buildWrite(
        destinationChapter: Chapter,
        matched: List<Chapter>,
        maxReadNumber: MigrationChapterNumber?,
        kind: MediaKind,
    ): MigrationChapterWrite {
        val isMappedRead = mappedRead(destinationChapter, matched, maxReadNumber)
        val isMappedBookmarked = matched.any { it.isBookmarked }
        val mappedPosition = matched.maxOfOrNull { it.position.index } ?: 0L

        return MigrationChapterWrite(
            path = destinationChapter.path,
            title = destinationChapter.title,
            sourceOrder = destinationChapter.sourceOrder,
            position = positionFor(kind, maxOf(a = destinationChapter.position.index, b = mappedPosition)),
            isRead = destinationChapter.isRead || isMappedRead,
            isBookmarked = destinationChapter.isBookmarked || isMappedBookmarked,
            sourcePaths = matched.map { it.path },
        )
    }

    private fun mappedRead(
        destinationChapter: Chapter,
        matched: List<Chapter>,
        maxReadNumber: MigrationChapterNumber?,
    ): Boolean {
        if (matched.isNotEmpty()) return matched.any { it.isRead }

        val number = parseNumber(destinationChapter)

        return maxReadNumber != null && number != null && number <= maxReadNumber
    }

    private fun parseNumber(chapter: Chapter): MigrationChapterNumber? =
        MigrationChapterNumberParser.parse(chapter.title)

    private fun positionFor(
        kind: MediaKind,
        index: Long,
    ): ReadingPosition =
        when (kind) {
            MediaKind.MANGA -> ReadingPosition.Page(index)
            MediaKind.NOVEL -> ReadingPosition.Text(index)
        }
}
