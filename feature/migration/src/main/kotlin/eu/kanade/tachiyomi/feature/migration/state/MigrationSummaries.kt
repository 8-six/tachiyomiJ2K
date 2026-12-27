package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.data.migration.MigrationApplyReport
import eu.kanade.tachiyomi.core.data.migration.MigrationPlanOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationWorkSummary
import eu.kanade.tachiyomi.domain.migration.MigrationChapterNumber
import eu.kanade.tachiyomi.domain.migration.MigrationChapterNumberParser
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import eu.kanade.tachiyomi.domain.migration.MigrationPlanningResult

private const val FRACTION_DIGITS = 3

internal fun MigrationWorkSummary.toSide(): MigrationSide =
    MigrationSide(
        key = key,
        title = title,
        sourceName = sourceName,
        coverUrl = coverUrl,
        chapterCount = chapterCount,
        lastChapterDate = lastChapterDate,
        sourceLanguage = sourceLanguage,
        readCount = readCount,
    )

/** What a list already shows of the work, until its own source answers. */
internal fun MigrationCandidateRow.toSide(): MigrationSide =
    MigrationSide(key = key, title = title, sourceName = sourceName, coverUrl = coverUrl)

internal fun MigrationOnlineCandidate.toRow(chapterCount: Int = 0): MigrationCandidateRow =
    MigrationCandidateRow(
        key = key,
        title = title,
        author = author,
        chapterCount = chapterCount,
        sourceName = sourceName,
        coverUrl = coverUrl,
    )

internal fun MigrationPlanOutcome.Planned.toSummary(): MigrationPlanSummary =
    MigrationPlanSummary(
        readCount = plan.readCount,
        history = plan.history.size,
        categories = plan.categories.size,
        tracking = plan.tracking.size,
        downloads = plan.downloads.size,
        unmatched = plan.unmatchedNames(),
        downloadsLeft = downloadsLeft,
    )

internal fun MigrationPlanningResult.Rejection.toError(): MigrationError =
    when (this) {
        is MigrationPlanningResult.Rejection.FormatMismatch -> MigrationError.FORMAT_MISMATCH
        is MigrationPlanningResult.Rejection.SameWork -> MigrationError.SAME_WORK
    }

internal fun migrationReceipt(
    source: MigrationSide,
    destination: MigrationSide,
    plan: MigrationPlan,
    report: MigrationApplyReport,
    trackers: MigrationTrackers,
): MigrationReceipt =
    MigrationReceipt(
        source = source,
        destination = destination,
        mode = plan.mode,
        readCount = plan.readCount,
        bookmarkCount = plan.chapters.count { chapter -> chapter.isBookmarked },
        history = report.writtenHistoryEntries,
        categories = plan.categories,
        tracking = plan.tracking.size,
        trackerNames = plan.tracking.mapNotNull { track -> trackers.name(track.syncId) },
        editedFields = plan.editedFields(),
        downloads = report.downloadRelocation.reassociatedOrExisting,
        downloadsFailed = report.downloadRelocation.failed,
        unmatched = plan.unmatchedNames(),
        downloadsLeft = report.remainingDownloads.count,
        downloadsLeftBytes = report.remainingDownloads.bytes,
    )

/** A destination already in the library may have reads of its own, which stay. */
internal fun MigrationSide.withReadsOf(plan: MigrationPlan): MigrationSide =
    copy(readCount = maxOf(a = readCount ?: 0, b = plan.readCount))

/** The read chapters the plan writes. */
internal val MigrationPlan.readCount: Int
    get() = chapters.count { chapter -> chapter.isRead }

private fun MigrationPlan.editedFields(): List<MigrationEditedField> =
    listOfNotNull(
        MigrationEditedField.TITLE.takeIf { customInfo?.title != null },
        MigrationEditedField.AUTHOR.takeIf { customInfo?.author != null },
        MigrationEditedField.ARTIST.takeIf { customInfo?.artist != null },
        MigrationEditedField.DESCRIPTION.takeIf { customInfo?.description != null },
        MigrationEditedField.GENRES.takeIf { customInfo?.genres != null },
        MigrationEditedField.STATUS.takeIf { customInfo?.status != null },
        MigrationEditedField.COVER.takeIf { hasCustomCover },
    )

private fun MigrationPlan.unmatchedNames(): List<String> =
    unmatched.sourceChapterTitles.map { title ->
        MigrationChapterNumberParser.parse(title)?.let(::chapterNumber) ?: title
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
