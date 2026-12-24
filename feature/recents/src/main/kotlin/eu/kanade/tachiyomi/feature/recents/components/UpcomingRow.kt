package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.CoverOrigins
import eu.kanade.tachiyomi.core.ui.cover.sourceCover
import eu.kanade.tachiyomi.core.ui.cover.tileSharedCover
import eu.kanade.tachiyomi.core.ui.cover.touchesSharedCover
import eu.kanade.tachiyomi.domain.release.ReleaseConfidence
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.UpcomingRelease

private val MonthlyDays = 28..31
private val CoverWidth = 36.dp
private val CoverHeight = 48.dp

/** A predicted release: "Chapter 46 · Weekly" under the title. The whole row opens the work's details. */
@Composable
internal fun UpcomingRow(
    release: UpcomingRelease,
    isCoverOutlined: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.extraSmall
    val outline =
        if (isCoverOutlined) {
            Modifier.border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant, shape = shape)
        } else {
            Modifier
        }

    val origin = "${CoverOrigins.RECENTS}:upcoming:${release.key}"

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .touchesSharedCover(work = release.work.key, origin = origin)
                .clickable(onClick = onClick)
                .padding(
                    horizontal = LocalTachiSpacing.current.scaled(RecentsRowHorizontal),
                    vertical = LocalTachiSpacing.current.scaled(4.dp),
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverImage(
            model = sourceCover(sourceId = release.work.key.sourceId, url = release.work.coverUrl),
            contentDescription = null,
            shape = shape,
            modifier =
                Modifier
                    .tileSharedCover(work = release.work.key, origin = origin, shape = shape)
                    .size(width = CoverWidth, height = CoverHeight)
                    .then(outline),
        )
        Column(modifier = Modifier.weight(1f).padding(horizontal = LocalTachiSpacing.current.scaled(RecentsCoverGap))) {
            Text(
                text = release.work.title,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.recents_release_detail, chapter(release), cadence(release)),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        EstimatedLabel()
    }
}

@Composable
private fun EstimatedLabel() {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Text(
            text = stringResource(R.string.recents_estimated),
            style = MaterialTheme.typography.labelSmall,
            modifier =
                Modifier
                    .padding(
                        horizontal = LocalTachiSpacing.current.scaled(6.dp),
                        vertical = LocalTachiSpacing.current.scaled(2.dp),
                    ),
        )
    }
}

@Composable
@ReadOnlyComposable
private fun chapter(release: UpcomingRelease): String {
    val number = release.chapterNumber

    return if (number == null) {
        stringResource(R.string.recents_next_chapter)
    } else {
        stringResource(R.string.recents_chapter_number, number)
    }
}

@Composable
@ReadOnlyComposable
private fun cadence(release: UpcomingRelease): String {
    val days = release.intervalDays

    return when {
        release.confidence == ReleaseConfidence.ROUGH -> irregularCadence(days)
        days in MonthlyDays -> stringResource(R.string.recents_cadence_monthly)
        days % DAYS_IN_WEEK == 0 -> weekCadence(weeks = days / DAYS_IN_WEEK)
        else -> dayCadence(days)
    }
}

// An interval of one has a word of its own instead of a plural: "one" also covers 0 in Portuguese.
@Composable
@ReadOnlyComposable
private fun irregularCadence(days: Int): String =
    if (days == 1) {
        stringResource(R.string.recents_cadence_irregular_daily)
    } else {
        pluralStringResource(id = R.plurals.recents_cadence_irregular, count = days, days)
    }

@Composable
@ReadOnlyComposable
private fun weekCadence(weeks: Int): String =
    if (weeks == 1) {
        stringResource(R.string.recents_cadence_weekly)
    } else {
        pluralStringResource(id = R.plurals.recents_cadence_weeks, count = weeks, weeks)
    }

@Composable
@ReadOnlyComposable
private fun dayCadence(days: Int): String =
    if (days == 1) {
        stringResource(R.string.recents_cadence_daily)
    } else {
        pluralStringResource(id = R.plurals.recents_cadence_days, count = days, days)
    }
