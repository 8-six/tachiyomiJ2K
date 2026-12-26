package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.data.migration.MigrationApplyReport
import eu.kanade.tachiyomi.domain.migration.MigrationChapterNumber
import eu.kanade.tachiyomi.domain.migration.MigrationChapterNumberParser
import eu.kanade.tachiyomi.domain.migration.MigrationConflict
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import eu.kanade.tachiyomi.domain.migration.MigrationPlanningResult

private const val FRACTION_DIGITS = 3

internal fun MigrationPlan.toSummary(): MigrationPlanSummary =
    MigrationPlanSummary(
        destinationTitle = destination.title,
        chapters = chapters.size,
        history = history.size,
        categories = categories,
        tracking = tracking.size,
        downloads = downloads.size,
        unmatchedChapters = unmatched.sourceChapters.size,
        conflicts = conflicts.map { conflict -> conflictRow(conflict) },
        unmatchedTitles = unmatched.sourceChapterTitles,
    )

internal fun MigrationPlanningResult.Rejection.toError(): MigrationError =
    when (this) {
        is MigrationPlanningResult.Rejection.FormatMismatch -> MigrationError.FORMAT_MISMATCH
        is MigrationPlanningResult.Rejection.SameWork -> MigrationError.SAME_WORK
    }

internal fun MigrationApplyReport.toSummary(destinationTitle: String): MigrationApplySummary =
    MigrationApplySummary(
        destinationTitle = destinationTitle,
        writtenChapters = writtenChapters,
        writtenHistoryEntries = writtenHistoryEntries,
        linkedCategories = linkedCategories,
        writtenTracking = writtenTracking,
        downloadsReassociated = downloadRelocation.reassociatedOrExisting,
        downloadsFailed = downloadRelocation.failed,
    )

private fun MigrationPlan.conflictRow(conflict: MigrationConflict): MigrationConflictRow =
    when (conflict) {
        is MigrationConflict.DuplicateChapterNumber -> {
            MigrationConflictRow(
                kind = MigrationConflictKind.DUPLICATE_DESTINATION_NUMBER,
                number = chapterNumber(conflict.number),
                count = conflict.destinationPaths.size,
            )
        }

        is MigrationConflict.DuplicateChapterTitle -> {
            MigrationConflictRow(
                kind = MigrationConflictKind.DUPLICATE_DESTINATION_TITLE,
                target = conflict.normalizedTitle,
                count = conflict.destinationPaths.size,
            )
        }

        is MigrationConflict.DuplicateSourceChapterNumber -> {
            MigrationConflictRow(
                kind = MigrationConflictKind.DUPLICATE_SOURCE_NUMBER,
                number = chapterNumber(conflict.number),
                count = conflict.sourcePaths.size,
            )
        }

        is MigrationConflict.ExistingChapterState -> {
            MigrationConflictRow(
                kind = MigrationConflictKind.EXISTING_CHAPTER_STATE,
                target = chapterNumberOrTitle(conflict.destinationPath),
            )
        }

        is MigrationConflict.ExistingHistory -> {
            MigrationConflictRow(
                kind = MigrationConflictKind.EXISTING_HISTORY,
                target = chapterTitleOrNumber(conflict.destinationPath),
            )
        }
    }

// The conflict messages already say "Chapter %s", so the destination chapter is named by its number when it has one.
private fun MigrationPlan.chapterNumberOrTitle(path: String): String {
    val chapter = chapters.firstOrNull { it.path == path } ?: return path

    return MigrationChapterNumberParser.parse(chapter.title)?.let(::chapterNumber)
        ?: chapter.title.takeIf { it.isNotBlank() }
        ?: path
}

// History reads naturally with the chapter's own title; a blank title falls back to its path.
private fun MigrationPlan.chapterTitleOrNumber(path: String): String {
    val chapter = chapters.firstOrNull { it.path == path } ?: return path

    return chapter.title.takeIf { it.isNotBlank() } ?: path
}

private fun chapterNumber(number: MigrationChapterNumber): String =
    if (number.fraction == 0) {
        number.whole.toString()
    } else {
        val fraction =
            number.fraction
                .toString()
                .padStart(FRACTION_DIGITS, '0')
                .trimEnd('0')

        "${number.whole}.$fraction"
    }
