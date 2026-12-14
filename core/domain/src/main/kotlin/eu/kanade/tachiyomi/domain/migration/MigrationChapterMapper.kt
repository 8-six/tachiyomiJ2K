package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition

internal object MigrationChapterMapper {
    fun map(
        source: List<Chapter>,
        destination: List<Chapter>,
        kind: MediaKind,
        conflicts: MutableList<MigrationConflict>,
    ): MigrationChapterMapping {
        val destinationNumbers = destination.associate { it.path to parseNumber(it) }
        val byNumber = uniqueDestinationByNumber(destination, destinationNumbers, conflicts)
        val byTitle = uniqueDestinationByTitle(destination, destinationNumbers, conflicts)
        val assigned = mutableMapOf<String, MutableList<Chapter>>()
        val sourceToDestination = mutableMapOf<String, String>()
        val sourceNumberPaths = mutableMapOf<MigrationChapterNumber, MutableList<String>>()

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

            if (number != null) {
                sourceNumberPaths.getOrPut(number) { mutableListOf() }.add(chapter.path)
            }
        }

        for ((number, paths) in sourceNumberPaths) {
            if (paths.size > 1) {
                conflicts += MigrationConflict.DuplicateSourceChapterNumber(number = number, sourcePaths = paths)
            }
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
                    conflicts = conflicts,
                )
            }

        return MigrationChapterMapping(writes = writes, sourceToDestination = sourceToDestination)
    }

    private fun uniqueDestinationByNumber(
        destination: List<Chapter>,
        numbers: Map<String, MigrationChapterNumber?>,
        conflicts: MutableList<MigrationConflict>,
    ): Map<MigrationChapterNumber, Chapter> {
        val grouped = destination.groupBy { numbers[it.path] }
        val unique = mutableMapOf<MigrationChapterNumber, Chapter>()

        for ((number, chapters) in grouped) {
            if (number == null) continue

            if (chapters.size == 1) {
                unique[number] = chapters.single()
            } else {
                conflicts +=
                    MigrationConflict.DuplicateChapterNumber(
                        number = number,
                        destinationPaths = chapters.map { it.path },
                    )
            }
        }

        return unique
    }

    private fun uniqueDestinationByTitle(
        destination: List<Chapter>,
        numbers: Map<String, MigrationChapterNumber?>,
        conflicts: MutableList<MigrationConflict>,
    ): Map<String, Chapter> {
        val grouped =
            destination
                .filter { numbers[it.path] == null }
                .groupBy { MigrationTitleNormalizer.normalizeTitle(it.title) }

        val unique = mutableMapOf<String, Chapter>()

        for ((title, chapters) in grouped) {
            if (chapters.size == 1) {
                unique[title] = chapters.single()
            } else {
                conflicts +=
                    MigrationConflict.DuplicateChapterTitle(
                        normalizedTitle = title,
                        destinationPaths = chapters.map { it.path },
                    )
            }
        }

        return unique
    }

    private fun buildWrite(
        destinationChapter: Chapter,
        matched: List<Chapter>,
        maxReadNumber: MigrationChapterNumber?,
        kind: MediaKind,
        conflicts: MutableList<MigrationConflict>,
    ): MigrationChapterWrite {
        val isMappedRead = mappedRead(destinationChapter, matched, maxReadNumber)
        val isMappedBookmarked = matched.any { it.isBookmarked }
        val mappedPosition = matched.maxOfOrNull { it.position.index } ?: 0L

        recordExistingStateConflict(destinationChapter, matched, conflicts)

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

    private fun recordExistingStateConflict(
        destinationChapter: Chapter,
        matched: List<Chapter>,
        conflicts: MutableList<MigrationConflict>,
    ) {
        if (matched.isEmpty()) return

        val isSourceRead = matched.any { it.isRead }
        val isSourceBookmarked = matched.any { it.isBookmarked }
        val sourcePosition = matched.maxOf { it.position.index }
        val hasDestinationState =
            destinationChapter.isRead || destinationChapter.isBookmarked || destinationChapter.position.index > 0L
        val hasDifference =
            destinationChapter.isRead != isSourceRead ||
                destinationChapter.isBookmarked != isSourceBookmarked ||
                destinationChapter.position.index != sourcePosition

        if (hasDestinationState && hasDifference) {
            conflicts +=
                MigrationConflict.ExistingChapterState(
                    sourcePaths = matched.map { it.path },
                    destinationPath = destinationChapter.path,
                    isSourceRead = isSourceRead,
                    isDestinationRead = destinationChapter.isRead,
                    isSourceBookmarked = isSourceBookmarked,
                    isDestinationBookmarked = destinationChapter.isBookmarked,
                    sourcePosition = sourcePosition,
                    destinationPosition = destinationChapter.position.index,
                )
        }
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
