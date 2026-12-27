package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiAppearance
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.UpcomingEvent
import eu.kanade.tachiyomi.feature.recents.state.UpcomingUiState
import java.time.LocalDate
import java.time.YearMonth

const val UPCOMING_CALENDAR_TAG = "upcoming_calendar"

// The calendar keeps its deliberate 24 dp corners at the default setting, scaled like the theme shapes otherwise.
private val CalendarCorner = 24.dp

internal fun calendarCornerRadius(corners: ThemeCorners): Dp = CalendarCorner * corners.scale

/** A month of predicted releases: a click on a marked day narrows the list under it to that day. */
@Composable
internal fun UpcomingCalendar(
    state: UpcomingUiState,
    onEvent: (UpcomingEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dates = rememberUpcomingDates()
    val isReduced = LocalReduceMotion.current
    val slide = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val shape = RoundedCornerShape(calendarCornerRadius(LocalTachiAppearance.current.corners))

    Surface(
        modifier = modifier.fillMaxWidth().testTag(UPCOMING_CALENDAR_TAG),
        shape = shape,
        color = tachiCardColor(),
    ) {
        Column(
            modifier =
                Modifier
                    .padding(
                        start = LocalTachiSpacing.current.scaled(4.dp),
                        end = LocalTachiSpacing.current.scaled(4.dp),
                        bottom = LocalTachiSpacing.current.scaled(4.dp),
                    ),
        ) {
            MonthHeader(
                title = dates.month(state.month),
                hasPrevious = state.hasPreviousMonth,
                hasNext = state.hasNextMonth,
                onEvent = onEvent,
            )
            WeekdayRow(dates = dates)
            AnimatedContent(
                targetState = state.month,
                transitionSpec = { monthTransition(isReduced = isReduced, slide = slide, fade = fade) },
                label = "calendar month",
            ) { month ->
                MonthGrid(month = month, dates = dates, state = state, onEvent = onEvent)
            }
        }
    }
}

@Composable
private fun MonthHeader(
    title: String,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onEvent: (UpcomingEvent) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier =
                Modifier
                    .weight(1f)
                    .padding(start = LocalTachiSpacing.current.scaled(12.dp))
                    .semantics {
                        heading()
                        liveRegion = LiveRegionMode.Polite
                    },
        )
        TachiIconButton(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = stringResource(R.string.recents_previous_month),
            onClick = { onEvent(UpcomingEvent.PreviousMonthClicked) },
            enabled = hasPrevious,
        )
        TachiIconButton(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = stringResource(R.string.recents_next_month),
            onClick = { onEvent(UpcomingEvent.NextMonthClicked) },
            enabled = hasNext,
        )
    }
}

// Each day names its weekday to the screen reader, so the initials stay silent.
@Composable
private fun WeekdayRow(dates: UpcomingDates) {
    Row(modifier = Modifier.padding(bottom = LocalTachiSpacing.current.scaled(2.dp)).clearAndSetSemantics {}) {
        dates.weekdays.forEach { day ->
            Text(
                text = dates.weekdayInitial(day),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    dates: UpcomingDates,
    state: UpcomingUiState,
    onEvent: (UpcomingEvent) -> Unit,
) {
    Column {
        dates.weeks(month).forEach { week ->
            Row {
                week.forEach { date ->
                    UpcomingDayCell(
                        date = date,
                        label = date?.let(dates::day).orEmpty(),
                        releases = state.releaseCounts[date] ?: 0,
                        mark = date?.let(state::markOf) ?: UpcomingDayMark.NONE,
                        onClick = { clicked: LocalDate -> onEvent(UpcomingEvent.DayClicked(clicked)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private fun UpcomingUiState.markOf(date: LocalDate): UpcomingDayMark =
    when {
        date == selectedDay -> UpcomingDayMark.SELECTED
        date == today -> UpcomingDayMark.TODAY
        date < today -> UpcomingDayMark.PAST
        else -> UpcomingDayMark.NONE
    }

private fun AnimatedContentTransitionScope<YearMonth>.monthTransition(
    isReduced: Boolean,
    slide: FiniteAnimationSpec<IntOffset>,
    fade: FiniteAnimationSpec<Float>,
): ContentTransform {
    if (isReduced) return EnterTransition.None togetherWith ExitTransition.None

    val direction =
        if (targetState > initialState) {
            AnimatedContentTransitionScope.SlideDirection.Start
        } else {
            AnimatedContentTransitionScope.SlideDirection.End
        }

    val enter = slideIntoContainer(towards = direction, animationSpec = slide) + fadeIn(fade)
    val exit = slideOutOfContainer(towards = direction, animationSpec = slide) + fadeOut(fade)

    return enter togetherWith exit
}
