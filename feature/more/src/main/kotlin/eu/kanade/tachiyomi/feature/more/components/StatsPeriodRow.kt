package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiDatePickerDialog
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.state.StatsPeriod
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import eu.kanade.tachiyomi.core.ui.R as UiR

/** The read duration week: week and day arrows, the range with its total, day chips and the date range picker. */
@Composable
internal fun StatsPeriodRow(
    period: StatsPeriod,
    selectedDay: LocalDate?,
    actions: StatsPeriodActions,
    modifier: Modifier = Modifier,
) {
    var isPickerOpen by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = scaled(4.dp))) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.stats_period_previous),
                onClick = { actions.onMove(-1) },
            )
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.stats_period_previous_day),
                onClick = { actions.onShift(-1) },
            )
            RangeSummary(period = period, onPickRange = { isPickerOpen = true }, modifier = Modifier.weight(1f))
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.stats_period_next_day),
                onClick = { actions.onShift(1) },
                enabled = !period.isLatest,
            )
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.stats_period_next),
                onClick = { actions.onMove(1) },
                enabled = !period.isLatest,
            )
        }

        PeriodDays(period = period, selectedDay = selectedDay, onSelectDay = actions.onSelectDay)
    }

    if (isPickerOpen) {
        RangePickerDialog(
            period = period,
            onDismiss = { isPickerOpen = false },
            onSelectRange = actions.onSelectRange,
        )
    }
}

@Composable
private fun RangeSummary(
    period: StatsPeriod,
    onPickRange: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)

    Column(modifier = modifier) {
        Text(
            text =
                stringResource(
                    R.string.stats_period_range,
                    period.start.format(formatter),
                    period.end.format(formatter),
                ),
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.stats_period_total, durationText(period.readDuration)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        TachiTextButton(onClick = onPickRange, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(R.string.stats_period_pick_range))
        }
    }
}

@Composable
private fun PeriodDays(
    period: StatsPeriod,
    selectedDay: LocalDate?,
    onSelectDay: (LocalDate) -> Unit,
) {
    val days =
        generateSequence(period.start) { day -> day.plusDays(1) }
            .takeWhile { day -> !day.isAfter(period.end) }
            .take(MAX_DAY_CHIPS)
            .toList()

    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(state = rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(scaled(4.dp)),
    ) {
        days.forEach { day ->
            TachiFilterChip(
                selected = day == selectedDay,
                onClick = { onSelectDay(day) },
                label = { Text(text = day.dayOfMonth.toString()) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RangePickerDialog(
    period: StatsPeriod,
    onDismiss: () -> Unit,
    onSelectRange: (start: LocalDate, end: LocalDate) -> Unit,
) {
    val startMillis =
        period.start
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
    val endMillis =
        period.end
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
    val pickerState =
        rememberDateRangePickerState(
            initialSelectedStartDateMillis = startMillis,
            initialSelectedEndDateMillis = endMillis,
        )

    TachiDatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TachiTextButton(
                onClick = {
                    val start = pickerState.selectedStartDateMillis?.let(::pickerDate)
                    val end = pickerState.selectedEndDateMillis?.let(::pickerDate)

                    if (start != null) {
                        onSelectRange(start, end ?: start)
                    }

                    onDismiss()
                },
                enabled = pickerState.selectedStartDateMillis != null,
            ) {
                Text(text = stringResource(UiR.string.ui_apply))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) {
                Text(text = stringResource(UiR.string.ui_cancel))
            }
        },
    ) {
        DateRangePicker(state = pickerState, modifier = Modifier.weight(1f))
    }
}

private fun pickerDate(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

private const val MAX_DAY_CHIPS = 31
