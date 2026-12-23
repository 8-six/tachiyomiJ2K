package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.data.migration.MigrationApplyReport
import eu.kanade.tachiyomi.domain.migration.MigrationChapterNumber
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
        conflicts = conflicts.map(::conflictRow),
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

private fun conflictRow(conflict: MigrationConflict): MigrationConflictRow =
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
                target = conflict.destinationPath,
            )
        }

        is MigrationConflict.ExistingHistory -> {
            MigrationConflictRow(
                kind = MigrationConflictKind.EXISTING_HISTORY,
                target = conflict.destinationPath,
            )
        }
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
