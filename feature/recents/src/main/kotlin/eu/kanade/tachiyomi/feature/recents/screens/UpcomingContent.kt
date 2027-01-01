package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.components.RecentsDates
import eu.kanade.tachiyomi.feature.recents.components.RecentsKindFilterMenu
import eu.kanade.tachiyomi.feature.recents.components.UpcomingRow
import eu.kanade.tachiyomi.feature.recents.components.rememberRecentsDates
import eu.kanade.tachiyomi.feature.recents.state.UpcomingDay
import eu.kanade.tachiyomi.feature.recents.state.UpcomingEvent
import eu.kanade.tachiyomi.feature.recents.state.UpcomingUiState
import java.time.LocalDate
import java.time.YearMonth
import eu.kanade.tachiyomi.core.ui.R as UiR

const val UPCOMING_LIST_TAG = "upcoming_list"

private val DateWidth = 56.dp
private val DayGap = 8.dp
private val ListBottom = 16.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpcomingContent(
    state: UpcomingUiState,
    onEvent: (UpcomingEvent) -> Unit,
    onWorkClick: (RecentsWork) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    TachiScaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TachiTopBar(
                title = stringResource(R.string.recents_upcoming),
                navigationIcon = {
                    TachiIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(UiR.string.ui_back),
                        onClick = onBack,
                    )
                },
                actions = {
                    if (state.hasNovels) {
                        RecentsKindFilterMenu(
                            selected = state.kindFilter,
                            onPick = { kind -> onEvent(UpcomingEvent.KindPicked(kind)) },
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        UpcomingBody(state = state, onWorkClick = onWorkClick, padding = padding)
    }
}

@Composable
private fun UpcomingBody(
    state: UpcomingUiState,
    onWorkClick: (RecentsWork) -> Unit,
    padding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val place = modifier.padding(padding).fillMaxSize()

    when {
        state.isLoading -> {
            DelayedLoadingState(modifier = place)
        }

        state.hasError -> {
            ErrorState(title = stringResource(R.string.recents_upcoming_error), modifier = place)
        }

        state.days.isEmpty() -> {
            EmptyState(
                title = stringResource(R.string.recents_no_upcoming),
                message = stringResource(R.string.recents_no_upcoming_message),
                modifier = place,
            )
        }

        else -> {
            Agenda(state = state, onWorkClick = onWorkClick, padding = padding, modifier = modifier)
        }
    }
}

@Composable
private fun Agenda(
    state: UpcomingUiState,
    onWorkClick: (RecentsWork) -> Unit,
    padding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val dates = rememberRecentsDates()
    val months = remember(state.days) { state.days.groupBy { day -> YearMonth.from(day.date) } }

    LazyColumn(
        modifier = modifier.padding(top = padding.calculateTopPadding()).fillMaxSize().testTag(UPCOMING_LIST_TAG),
        contentPadding = padding.belowBar(end = scaled(ListBottom)),
    ) {
        item(key = "note", contentType = "note") {
            Text(
                text = stringResource(R.string.recents_upcoming_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = TachiTokens.ListHorizontalMargin).padding(top = scaled(12.dp)),
            )
        }

        for ((month, days) in months) {
            item(key = "month|$month", contentType = "month") {
                TachiSectionTitle(title = dates.month(month), isOverCards = false, modifier = tachiRowMotion())
            }

            days.forEachIndexed { index, day ->
                if (index > 0) item(key = "gap|${day.date}", contentType = "gap") { DayGap() }
                agendaDay(day = day, isOutlined = state.isOutlineOnCovers, dates = dates, onWorkClick = onWorkClick)
            }
        }
    }
}

@Composable
private fun DayGap() {
    Spacer(modifier = Modifier.padding(top = scaled(DayGap)))
}

private fun LazyListScope.agendaDay(
    day: UpcomingDay,
    isOutlined: Boolean,
    dates: RecentsDates,
    onWorkClick: (RecentsWork) -> Unit,
) {
    itemsIndexed(
        items = day.releases,
        key = { _, release -> release.key },
        contentType = { _, _ -> "release" },
    ) { index, release ->
        Row(
            modifier = tachiRowMotion().padding(end = TachiTokens.CardMargin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (index == 0) {
                AgendaDate(date = day.date, dates = dates)
            } else {
                Spacer(modifier = Modifier.width(DateWidth))
            }

            UpcomingRow(
                release = release,
                isOutlined = isOutlined,
                onClick = { onWorkClick(release.work) },
                modifier =
                    Modifier
                        .weight(1f)
                        .tachiCardRow(isFirst = index == 0, isLast = index == day.releases.lastIndex, margin = 0.dp),
            )
        }
    }
}

// The weekday over the day of the month, read out as the whole date.
@Composable
private fun AgendaDate(
    date: LocalDate,
    dates: RecentsDates,
) {
    val spoken = dates.day(date)

    Column(
        modifier =
            Modifier.width(DateWidth).clearAndSetSemantics {
                contentDescription = spoken
                heading()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = dates.weekday(date), style = MaterialTheme.typography.labelMedium, maxLines = 1)
        Text(text = date.dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge, maxLines = 1)
    }
}

@Preview
@Composable
private fun UpcomingContentPreview() {
    TachiTheme(dynamicColor = false) {
        UpcomingContent(state = UpcomingUiState(isLoading = false), onEvent = {}, onWorkClick = {}, onBack = {})
    }
}
