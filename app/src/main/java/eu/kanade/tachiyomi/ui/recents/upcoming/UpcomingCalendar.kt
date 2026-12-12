package eu.kanade.tachiyomi.ui.recents.upcoming

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

// 8SIX -->

/**
 * A month calendar of expected releases, like Mihon's upcoming screen: a dot per series on each day (up to three),
 * today outlined, and a tap on a day with releases scrolls the list below to it.
 *
 * @param counts series expected per day.
 * @param lastMonth the last month that can have entries; earlier than this month is never shown.
 */
@Composable
fun UpcomingCalendar(
    counts: Map<LocalDate, Int>,
    lastMonth: YearMonth,
    selected: LocalDate?,
    onDayClick: (LocalDate) -> Unit,
) {
    val today = remember { LocalDate.now() }
    val firstMonth = remember { YearMonth.from(today) }
    var month by remember { mutableStateOf(firstMonth) }
    val locale = Locale.getDefault()
    val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        // 8SIX: the corners of the Recents containers around it
        shape = RoundedCornerShape(dimensionResource(R.dimen.container_main_corner)),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) } +
                        " " + month.year,
                    // Like the Recents section headings
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                )
                IconButton(onClick = { month = month.minusMonths(1) }, enabled = month > firstMonth) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.previous_month))
                }
                IconButton(onClick = { month = month.plusMonths(1) }, enabled = month < lastMonth) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.next_month))
                }
            }
            Row {
                (0 until 7).forEach { offset ->
                    Text(
                        firstDayOfWeek.plus(offset.toLong()).getDisplayName(TextStyle.NARROW, locale),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                    )
                }
            }
            AnimatedContent(
                targetState = month,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(tween(220)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(220)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(160)))
                },
                label = "upcoming month",
            ) { shown ->
                MonthGrid(shown, firstDayOfWeek, today, counts, selected, onDayClick)
            }
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    firstDayOfWeek: DayOfWeek,
    today: LocalDate,
    counts: Map<LocalDate, Int>,
    selected: LocalDate?,
    onDayClick: (LocalDate) -> Unit,
) {
    val first = month.atDay(1)
    val leading = (first.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val cells = leading + month.lengthOfMonth()
    val weeks = (cells + 6) / 7
    Column {
        repeat(weeks) { week ->
            Row {
                repeat(7) { column ->
                    val day = week * 7 + column - leading + 1
                    Box(modifier = Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (day in 1..month.lengthOfMonth()) {
                            val date = month.atDay(day)
                            DayCell(date, date == today, date == selected, counts[date] ?: 0, onDayClick)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    count: Int,
    onDayClick: (LocalDate) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    // 8SIX: M3 Expressive spring motion, so selecting a day eases in instead of snapping
    val background by animateColorAsState(
        if (isSelected) colors.primary else Color.Transparent,
        animationSpec = spring(stiffness = 400f),
        label = "upcoming day",
    )
    // 8SIX: the selected day morphs from a circle to a rounded square (M3 Expressive shape change)
    val corner by animateIntAsState(if (isSelected) 32 else 50, animationSpec = spring(stiffness = 400f), label = "upcoming day shape")
    val shape = RoundedCornerShape(percent = corner)
    val tint = if (count > 0 && !isSelected) colors.primaryContainer.copy(alpha = 0.45f) else Color.Transparent
    val resources = LocalContext.current.resources
    val description =
        remember(date, count) {
            val day = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(date)
            if (count > 0) resources.getQuantityString(R.plurals.n_manga_on_date, count, day, count) else day
        }
    val textColor =
        when {
            isSelected -> colors.onPrimary
            count > 0 || isToday -> colors.onSurface
            else -> colors.onSurfaceVariant.copy(alpha = 0.6f)
        }
    // 8SIX <--
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier =
            Modifier
                .padding(4.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                    selected = isSelected
                }.clip(CircleShape)
                .background(background)
                .then(if (isToday && !isSelected) Modifier.border(1.dp, colors.primary, CircleShape) else Modifier)
                .then(if (count > 0) Modifier.clickable(role = Role.Button) { onDayClick(date) } else Modifier)
                .size(40.dp),
    ) {
        Text(
            date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (count > 0 || isToday) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor,
        )
        // 8SIX: dots for a few series, a count badge for a busy day
        if (count > 3) {
            Text(
                "+$count",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) colors.onPrimary else colors.primary,
                modifier = Modifier.height(10.dp),
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.height(6.dp).padding(top = 2.dp)) {
                repeat(count) {
                    Box(Modifier.size(4.dp).clip(CircleShape).background(if (isSelected) colors.onPrimary else colors.primary))
                }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}
// 8SIX <--
