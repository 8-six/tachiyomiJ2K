package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDatePickerDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.domain.library.LibrarySearchComparator
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibrarySearchInsert
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** J2K's day pickers for "Date added", from the first work added ([earliest]) to today. */
@Composable
internal fun LibrarySearchDateDialog(
    pick: LibrarySearchDatePick,
    earliest: Long?,
    onInsert: (LibrarySearchInsert) -> Unit,
    onDismiss: () -> Unit,
) {
    val days = remember(earliest) { selectableDays(earliest = earliest, zone = ZoneId.systemDefault()) }
    val comparator = pick.comparator

    if (comparator == null) {
        RangeDialog(pick = pick, days = days, onInsert = onInsert, onDismiss = onDismiss)
    } else {
        DayDialog(pick = pick, comparator = comparator, days = days, onInsert = onInsert, onDismiss = onDismiss)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayDialog(
    pick: LibrarySearchDatePick,
    comparator: LibrarySearchComparator,
    days: LibrarySearchDays,
    onInsert: (LibrarySearchInsert) -> Unit,
    onDismiss: () -> Unit,
) {
    val picker = rememberDatePickerState(yearRange = days.years, selectableDates = days)
    val day = picker.selectedDateMillis?.let(::pickerDay)

    SearchPickerDialog(
        onApply =
            day?.let { picked ->
                { onInsert(LibrarySearchInsert.date(option = pick.option, comparator = comparator, day = picked)) }
            },
        onDismiss = onDismiss,
    ) {
        DatePicker(state = picker)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RangeDialog(
    pick: LibrarySearchDatePick,
    days: LibrarySearchDays,
    onInsert: (LibrarySearchInsert) -> Unit,
    onDismiss: () -> Unit,
) {
    val picker = rememberDateRangePickerState(yearRange = days.years, selectableDates = days)
    val start = picker.selectedStartDateMillis?.let(::pickerDay)
    val end = picker.selectedEndDateMillis?.let(::pickerDay)

    SearchPickerDialog(
        onApply =
            if (start != null && end != null) {
                { onInsert(LibrarySearchInsert.dateRange(option = pick.option, start = start, end = end)) }
            } else {
                null
            },
        onDismiss = onDismiss,
    ) { pickerModifier ->
        DateRangePicker(state = picker, modifier = pickerModifier)
    }
}

// Apply waits for a full pick: [onApply] is null until then.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchPickerDialog(
    onApply: (() -> Unit)?,
    onDismiss: () -> Unit,
    picker: @Composable (Modifier) -> Unit,
) {
    TachiDatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TachiTextButton(onClick = { onApply?.invoke() }, enabled = onApply != null) {
                Text(text = stringResource(R.string.library_search_apply))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) { Text(text = stringResource(R.string.library_search_cancel)) }
        },
    ) {
        // The range picker takes all the height it gets, so it leaves room for the buttons.
        picker(Modifier.weight(1f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
internal class LibrarySearchDays(
    private val first: LocalDate?,
    private val today: LocalDate,
) : SelectableDates {
    val years: IntRange = (first?.year ?: DatePickerDefaults.YearRange.first)..today.year

    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
        val day = pickerDay(utcTimeMillis)

        return day <= today && (first == null || day >= first)
    }

    override fun isSelectableYear(year: Int): Boolean = year in years
}

private fun selectableDays(
    earliest: Long?,
    zone: ZoneId,
): LibrarySearchDays =
    LibrarySearchDays(
        first = earliest?.let { millis -> Instant.ofEpochMilli(millis).atZone(zone).toLocalDate() },
        today = LocalDate.now(zone),
    )

// The pickers give the start of the picked day in UTC.
private fun pickerDay(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
