package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.feature.recents.R
import java.time.LocalDate

private const val MAX_DOTS = 3
private val CellHeight = 48.dp
private val CircleSize = 38.dp
private val DotSize = 4.dp
private val TodayOutline = 1.dp

/** A day of the calendar, with a dot per predicted release up to three; an empty box when [date] is null. */
@Suppress("LongParameterList") // What the cell shows and its click.
@Composable
internal fun UpcomingDayCell(
    date: LocalDate?,
    label: String,
    releases: Int,
    mark: UpcomingDayMark,
    onClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (date == null) {
        Box(modifier = modifier.height(CellHeight))
    } else {
        val description = dayDescription(label = label, releases = releases, isToday = mark == UpcomingDayMark.TODAY)
        val click =
            if (releases > 0) {
                Modifier.selectable(
                    selected = mark == UpcomingDayMark.SELECTED,
                    role = Role.Button,
                    onClick = { onClick(date) },
                )
            } else {
                Modifier
            }

        Box(
            modifier =
                modifier
                    .height(CellHeight)
                    .clip(MaterialTheme.shapes.medium)
                    .then(click)
                    .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            DayCircle(day = date.dayOfMonth, releases = releases, mark = mark)
        }
    }
}

@Composable
private fun DayCircle(
    day: Int,
    releases: Int,
    mark: UpcomingDayMark,
) {
    val hasReleases = releases > 0
    val content = dayContent(mark = mark, hasReleases = hasReleases)
    val typography = MaterialTheme.typography

    Surface(
        modifier = Modifier.size(CircleSize).clearAndSetSemantics {},
        shape = CircleShape,
        color = dayContainer(mark = mark, hasReleases = hasReleases),
        contentColor = content,
        border =
            BorderStroke(TodayOutline, MaterialTheme.colorScheme.primary)
                .takeIf { mark == UpcomingDayMark.TODAY },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = day.toString(),
                style = if (hasReleases) typography.labelLarge else typography.bodyMedium,
                maxLines = 1,
            )

            if (hasReleases) {
                val isSelected = mark == UpcomingDayMark.SELECTED

                ReleaseDots(
                    count = releases,
                    color = if (isSelected) content else MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun ReleaseDots(
    count: Int,
    color: Color,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(2.dp))) {
        repeat(count.coerceAtMost(MAX_DOTS)) {
            Box(modifier = Modifier.size(DotSize).background(color = color, shape = CircleShape))
        }
    }
}

@Composable
@ReadOnlyComposable
private fun dayContainer(
    mark: UpcomingDayMark,
    hasReleases: Boolean,
): Color =
    when {
        mark == UpcomingDayMark.SELECTED -> MaterialTheme.colorScheme.primary
        hasReleases -> MaterialTheme.colorScheme.secondaryContainer
        else -> Color.Transparent
    }

@Composable
@ReadOnlyComposable
private fun dayContent(
    mark: UpcomingDayMark,
    hasReleases: Boolean,
): Color =
    when {
        mark == UpcomingDayMark.SELECTED -> MaterialTheme.colorScheme.onPrimary
        hasReleases -> MaterialTheme.colorScheme.onSecondaryContainer
        mark == UpcomingDayMark.TODAY -> MaterialTheme.colorScheme.primary
        mark == UpcomingDayMark.PAST -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

@Composable
@ReadOnlyComposable
private fun dayDescription(
    label: String,
    releases: Int,
    isToday: Boolean,
): String {
    val day = if (isToday) stringResource(R.string.recents_today_date, label) else label

    return if (releases == 0) {
        day
    } else {
        pluralStringResource(id = R.plurals.recents_day_releases, count = releases, day, releases)
    }
}
