package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.bottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.components.UpcomingCalendar
import eu.kanade.tachiyomi.feature.recents.components.UpcomingDayHeader
import eu.kanade.tachiyomi.feature.recents.components.UpcomingRow
import eu.kanade.tachiyomi.feature.recents.components.rememberUpcomingDates
import eu.kanade.tachiyomi.feature.recents.state.UpcomingEvent
import eu.kanade.tachiyomi.feature.recents.state.UpcomingUiState

const val UPCOMING_LIST_TAG = "upcoming_list"

// From here the calendar sits beside the list instead of on top of it.
private val TwoPaneMinWidth = 600.dp
private val CalendarPaneWidth = 344.dp

/** The month grid stays while the dates load and when there is none, with what is missing under it. */
@Composable
internal fun UpcomingContent(
    state: UpcomingUiState,
    onEvent: (UpcomingEvent) -> Unit,
    onWorkClick: (RecentsWork) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.hasError) {
        ErrorState(
            title = stringResource(R.string.recents_upcoming_error),
            modifier = modifier.fillMaxSize().bottomBarPadding(),
        )
    } else {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val isTwoPane = maxWidth >= TwoPaneMinWidth

            Row {
                if (isTwoPane) {
                    CalendarWithNote(
                        state = state,
                        onEvent = onEvent,
                        modifier =
                            Modifier
                                .width(CalendarPaneWidth)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = LocalTachiSpacing.current.scaled(8.dp),
                                    top = LocalTachiSpacing.current.scaled(4.dp),
                                    bottom = LocalTachiSpacing.current.scaled(16.dp) + LocalBottomBarPadding.current,
                                ),
                    )
                }

                UpcomingList(
                    state = state,
                    isCalendarShown = !isTwoPane,
                    onEvent = onEvent,
                    onWorkClick = onWorkClick,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

@Suppress("LongParameterList") // The state, the layout switch and the two ways out.
@Composable
private fun UpcomingList(
    state: UpcomingUiState,
    isCalendarShown: Boolean,
    onEvent: (UpcomingEvent) -> Unit,
    onWorkClick: (RecentsWork) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isReduced = LocalReduceMotion.current

    LazyColumn(
        modifier = modifier.testTag(UPCOMING_LIST_TAG),
        contentPadding =
            PaddingValues(
                top = LocalTachiSpacing.current.scaled(4.dp),
                bottom = LocalTachiSpacing.current.scaled(16.dp) + LocalBottomBarPadding.current,
            ),
    ) {
        if (isCalendarShown) {
            item(key = "calendar", contentType = "calendar") {
                CalendarWithNote(
                    state = state,
                    onEvent = onEvent,
                    modifier = Modifier.padding(horizontal = LocalTachiSpacing.current.scaled(8.dp)),
                )
            }
        }

        if (state.isLoading) {
            item(key = "loading", contentType = "loading") { DelayedLoadingState() }
        } else if (state.shownDays.isEmpty()) {
            item(key = "empty|${state.month}", contentType = "empty") {
                NoReleases(state = state, onEvent = onEvent)
            }
        }

        upcomingDays(state = state, isReduced = isReduced, onEvent = onEvent, onWorkClick = onWorkClick)
    }
}

private fun LazyListScope.upcomingDays(
    state: UpcomingUiState,
    isReduced: Boolean,
    onEvent: (UpcomingEvent) -> Unit,
    onWorkClick: (RecentsWork) -> Unit,
) {
    val onShowMonth = { onEvent(UpcomingEvent.WholeMonthClicked) }.takeIf { state.selectedDay != null }

    state.shownDays.forEach { day ->
        item(key = "day|${day.date}", contentType = "day") {
            UpcomingDayHeader(
                date = day.date,
                today = state.today,
                modifier = Modifier.moving(scope = this, isReduced = isReduced),
                onShowMonth = onShowMonth,
            )
        }

        itemsIndexed(
            items = day.releases,
            key = { _, release -> release.key },
            contentType = { _, _ -> "release" },
        ) { index, release ->
            UpcomingRow(
                release = release,
                isCoverOutlined = state.isOutlineOnCovers,
                onClick = { onWorkClick(release.work) },
                modifier =
                    Modifier
                        .moving(scope = this, isReduced = isReduced)
                        .tachiCardRow(isFirst = index == 0, isLast = index == day.releases.lastIndex),
            )
        }
    }
}

private fun Modifier.moving(
    scope: LazyItemScope,
    isReduced: Boolean,
): Modifier = if (isReduced) this else with(scope) { animateItem() }

@Composable
private fun CalendarWithNote(
    state: UpcomingUiState,
    onEvent: (UpcomingEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        UpcomingCalendar(state = state, onEvent = onEvent)

        if (state.days.isNotEmpty()) {
            Text(
                text = stringResource(R.string.recents_upcoming_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier =
                    Modifier
                        .padding(
                            horizontal = LocalTachiSpacing.current.scaled(8.dp),
                            vertical = LocalTachiSpacing.current.scaled(4.dp),
                        ),
            )
        }
    }
}

// The search, a library without dates yet, or only this month. The calendar stays above or beside this state.
@Composable
private fun NoReleases(
    state: UpcomingUiState,
    onEvent: (UpcomingEvent) -> Unit,
) {
    val onShowMonth: (() -> Unit)? =
        state.selectedDay?.let { { onEvent(UpcomingEvent.WholeMonthClicked) } }

    when {
        state.days.isNotEmpty() -> {
            EmptyState(
                title = stringResource(R.string.recents_no_upcoming),
                message = stringResource(R.string.recents_no_upcoming_in, rememberUpcomingDates().month(state.month)),
                actionLabel = onShowMonth?.let { stringResource(R.string.recents_show_whole_month) },
                onAction = onShowMonth,
            )
        }

        state.query.isNotBlank() -> {
            EmptyState(
                title = stringResource(R.string.recents_no_results),
                icon = Icons.Default.Search,
            )
        }

        else -> {
            EmptyState(
                title = stringResource(R.string.recents_no_upcoming),
                message = stringResource(R.string.recents_no_upcoming_message),
            )
        }
    }
}
