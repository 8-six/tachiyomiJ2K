package eu.kanade.tachiyomi.ui.recents.upcoming

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.RecyclerView
import coil.dispose
import com.google.android.material.shape.CornerFamily
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.data.image.coil.loadManga
import eu.kanade.tachiyomi.databinding.RecentMangaItemBinding
import eu.kanade.tachiyomi.util.compose.AppComposeTheme
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.system.timeSpanFromNow
import eu.kanade.tachiyomi.util.view.clipToRoundedCorners
import eu.kanade.tachiyomi.util.view.densityMargins
import eu.kanade.tachiyomi.util.view.setCards
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Calendar

// 8SIX -->

/**
 * Day headings (the Recents section header) followed by the series expected that day, each day's
 * series drawn as one group of Recents container cards (rounded group ends, inset dividers).
 */
class UpcomingAdapter(
    private val showOutline: Boolean,
    private val uniformCovers: Boolean,
    private val onClick: (Manga) -> Unit,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    sealed interface Row {
        data object Calendar : Row

        data class Day(
            val dayStart: Long,
            val count: Int,
        ) : Row

        data class Series(
            val entry: UpcomingEntry,
            val first: Boolean,
            val last: Boolean,
        ) : Row
    }

    private var rows: List<Row> = emptyList()

    // Calendar state, read by the calendar row's composition so a new list or selection redraws it
    private var calendarCounts by mutableStateOf<Map<LocalDate, Int>>(emptyMap())
    private var calendarLastMonth by mutableStateOf(YearMonth.now())
    var selectedDay by mutableStateOf<LocalDate?>(null)

    /** Called with a calendar day that has releases. */
    var onDayClick: (LocalDate) -> Unit = {}

    fun submit(entries: List<UpcomingEntry>) {
        val zone = ZoneId.systemDefault()
        calendarCounts =
            entries
                .groupingBy { Instant.ofEpochMilli(it.expected).atZone(zone).toLocalDate() }
                .eachCount()
        calendarLastMonth = calendarCounts.keys.maxOrNull()?.let { YearMonth.from(it) } ?: YearMonth.now()
        rows =
            listOf(Row.Calendar) +
            entries
                .groupBy { startOfDay(it.expected) }
                .flatMap { (day, items) ->
                    listOf(Row.Day(day, items.size)) +
                        items.mapIndexed { index, entry -> Row.Series(entry, index == 0, index == items.lastIndex) }
                }
        @Suppress("NotifyDataSetChanged")
        notifyDataSetChanged()
    }

    override fun getItemCount() = rows.size

    override fun getItemViewType(position: Int) =
        when (rows[position]) {
            Row.Calendar -> TYPE_CALENDAR
            is Row.Day -> TYPE_DAY
            is Row.Series -> TYPE_SERIES
        }

    /** The position of the heading of [date], for scrolling to it from the calendar. */
    fun positionOf(date: LocalDate): Int {
        val dayStart = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return rows.indexOfFirst { it is Row.Day && it.dayStart == dayStart }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_CALENDAR -> CalendarHolder(ComposeView(parent.context))
            TYPE_DAY -> DayHolder(inflater.inflate(R.layout.recent_chapters_section_item, parent, false))
            else -> SeriesHolder(RecentMangaItemBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int,
    ) {
        when (val row = rows[position]) {
            Row.Calendar -> Unit
            is Row.Day -> (holder as DayHolder).bind(row)
            is Row.Series -> (holder as SeriesHolder).bind(row)
        }
    }

    private inner class CalendarHolder(
        view: ComposeView,
    ) : RecyclerView.ViewHolder(view) {
        init {
            view.layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            view.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            view.setContent {
                AppComposeTheme {
                    UpcomingCalendar(calendarCounts, calendarLastMonth, selectedDay) { onDayClick(it) }
                }
            }
        }
    }

    private class DayHolder(
        view: View,
    ) : RecyclerView.ViewHolder(view) {
        private val title: TextView = view.findViewById(R.id.section_text)

        init {
            view.findViewById<View>(R.id.last_updated_text).isVisible = false
        }

        /** Same heading as the Recents date headers: relative day and number of series. */
        fun bind(row: Row.Day) {
            val day = upcomingDayLabel(itemView.context, row.dayStart)
            title.text = itemView.resources.getQuantityString(R.plurals.n_manga_on_date, row.count, day, row.count)
        }
    }

    private inner class SeriesHolder(
        private val binding: RecentMangaItemBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        init {
            setupUpcomingRow(binding, showOutline, uniformCovers)
        }

        fun bind(row: Row.Series) {
            bindUpcomingRow(binding, row.entry, showDay = false, onClick = onClick)
            setUpcomingRowCorners(binding, row.first, row.last)
        }
    }

    companion object {
        private const val TYPE_DAY = 0
        private const val TYPE_CALENDAR = 2
        const val TYPE_SERIES = 1

        fun startOfDay(millis: Long): Long =
            Calendar
                .getInstance()
                .apply {
                    timeInMillis = millis
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
    }
}

/**
 * One-time setup of a Recents row used for an upcoming series: a contained card like the grouped
 * Recents sections, with a uniform cover and no chapter buttons.
 */
internal fun setupUpcomingRow(
    binding: RecentMangaItemBinding,
    showOutline: Boolean,
    // 8SIX: the Recents "uniform covers" setting, so the covers look like the rows around them
    uniformCovers: Boolean,
) {
    val context = binding.root.context
    setCards(showOutline, binding.card, null)
    // 8SIX: Settings → Appearance → Density, as in Recents
    binding.cardLayout.densityMargins(top = 6, bottom = 6)
    binding.buttonLayout.isVisible = false
    binding.progress.isVisible = false
    binding.moreChaptersLayout.isVisible = false
    binding.endView.isVisible = false
    val cardColor = context.getResourceColor(R.attr.colorSurfaceContainerLowest)
    binding.recentCard.updateLayoutParams<ViewGroup.MarginLayoutParams> {
        marginStart = 8.dpToPx
        marginEnd = 8.dpToPx
    }
    binding.recentCard.setCardBackgroundColor(cardColor)
    binding.card.setCardBackgroundColor(cardColor)
    binding.coverThumbnail.adjustViewBounds = !uniformCovers
    binding.coverThumbnail.scaleType = if (uniformCovers) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
    listOf(binding.coverThumbnail, binding.card).forEach {
        it.updateLayoutParams<ViewGroup.LayoutParams> {
            width = if (uniformCovers) ViewGroup.LayoutParams.MATCH_PARENT else ViewGroup.LayoutParams.WRAP_CONTENT
        }
    }
}

/** Rounds the card's corners at the ends of its group, like a Recents section. */
internal fun setUpcomingRowCorners(
    binding: RecentMangaItemBinding,
    top: Boolean,
    bottom: Boolean,
) {
    val resources = binding.root.resources
    val main = resources.getDimension(R.dimen.container_main_corner)
    val sub = resources.getDimension(R.dimen.container_sub_corner)
    val topRadius = if (top) main else sub
    val bottomRadius = if (bottom) main else sub
    binding.mainView.clipToRoundedCorners(topRadius, bottomRadius)
    binding.recentCard.shapeAppearanceModel =
        binding.recentCard.shapeAppearanceModel
            .toBuilder()
            .setTopLeftCorner(CornerFamily.ROUNDED, topRadius)
            .setTopRightCorner(CornerFamily.ROUNDED, topRadius)
            .setBottomLeftCorner(CornerFamily.ROUNDED, bottomRadius)
            .setBottomRightCorner(CornerFamily.ROUNDED, bottomRadius)
            .build()
}

/**
 * Laid out like a Recents row: the title, then what is expected in the place of the chapter, then a body with the
 * release rhythm and when the series last updated, like Recents' "Updated …" line.
 *
 * @param showDay show the expected day on the second line, for lists without day headings.
 */
internal fun bindUpcomingRow(
    binding: RecentMangaItemBinding,
    entry: UpcomingEntry,
    showDay: Boolean,
    onClick: (Manga) -> Unit,
) {
    val resources = binding.root.resources
    binding.title.text = entry.manga.title
    val context = binding.root.context
    val interval = resources.getQuantityString(R.plurals.upcoming_interval, entry.intervalDays, entry.intervalDays)
    val updated =
        entry.manga.last_update
            .takeIf { it > 0 }
            ?.let { context.timeSpanFromNow(R.string.updated_, it) }
    binding.subtitle.text =
        if (showDay) {
            upcomingDayLabel(context, UpcomingAdapter.startOfDay(entry.expected))
        } else {
            interval
        }
    binding.body.maxLines = 2
    binding.body.text = listOfNotNull(interval.takeIf { showDay }, updated).joinToString("\n")
    binding.body.isVisible = binding.body.text.isNotEmpty()
    binding.coverThumbnail.dispose()
    binding.coverThumbnail.loadManga(entry.manga)
    binding.mainView.setOnClickListener { onClick(entry.manga) }
    binding.cardLayout.setOnClickListener { onClick(entry.manga) }
}

/**
 * "Today" and "Tomorrow" as words, the rest of the week as the weekday with its date ("Fri, Dec 18") and later days
 * as the date, instead of "In 12 days": the date is what the heading is for.
 */
internal fun upcomingDayLabel(
    context: android.content.Context,
    dayStart: Long,
): CharSequence {
    val today = UpcomingAdapter.startOfDay(System.currentTimeMillis())
    val days = (dayStart - today) / DateUtils.DAY_IN_MILLIS
    return when {
        days in -1L..1L -> DateUtils.getRelativeTimeSpanString(dayStart, today, DateUtils.DAY_IN_MILLIS)
        days < 7 ->
            DateUtils.formatDateTime(
                context,
                dayStart,
                DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_ALL,
            )
        else -> DateUtils.formatDateTime(context, dayStart, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_ALL)
    }
}
// 8SIX <--
