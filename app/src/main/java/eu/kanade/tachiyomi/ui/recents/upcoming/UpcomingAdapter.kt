package eu.kanade.tachiyomi.ui.recents.upcoming

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import coil.dispose
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.data.image.coil.loadManga
import eu.kanade.tachiyomi.databinding.MangaListItemBinding
import eu.kanade.tachiyomi.util.view.setCards
import java.util.Calendar

// 8SIX -->

/** Day headings (the Recents section header) followed by the series expected that day. */
class UpcomingAdapter(
    private val showOutline: Boolean,
    private val onClick: (Manga) -> Unit,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    sealed interface Row {
        data class Day(
            val dayStart: Long,
            val count: Int,
        ) : Row

        data class Series(
            val entry: UpcomingEntry,
        ) : Row
    }

    private var rows: List<Row> = emptyList()

    fun submit(entries: List<UpcomingEntry>) {
        rows =
            entries
                .groupBy { startOfDay(it.expected) }
                .flatMap { (day, items) -> listOf(Row.Day(day, items.size)) + items.map { Row.Series(it) } }
        @Suppress("NotifyDataSetChanged")
        notifyDataSetChanged()
    }

    override fun getItemCount() = rows.size

    override fun getItemViewType(position: Int) = if (rows[position] is Row.Day) TYPE_DAY else TYPE_SERIES

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_DAY) {
            DayHolder(inflater.inflate(R.layout.recent_chapters_section_item, parent, false))
        } else {
            SeriesHolder(MangaListItemBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int,
    ) {
        when (val row = rows[position]) {
            is Row.Day -> (holder as DayHolder).bind(row)
            is Row.Series -> (holder as SeriesHolder).bind(row.entry)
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
            val today = startOfDay(System.currentTimeMillis())
            val day = DateUtils.getRelativeTimeSpanString(row.dayStart, today, DateUtils.DAY_IN_MILLIS)
            title.text = itemView.resources.getQuantityString(R.plurals.n_manga_on_date, row.count, day, row.count)
        }
    }

    private inner class SeriesHolder(
        private val binding: MangaListItemBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        init {
            setupUpcomingRow(binding, showOutline)
        }

        fun bind(entry: UpcomingEntry) = bindUpcomingRow(binding, entry, showDay = false, onClick = onClick)
    }

    companion object {
        private const val TYPE_DAY = 0
        private const val TYPE_SERIES = 1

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

/** One-time setup of a library list row used for an upcoming series. */
internal fun setupUpcomingRow(
    binding: MangaListItemBinding,
    showOutline: Boolean,
) {
    setCards(showOutline, binding.card, binding.unreadDownloadBadge.badgeView)
    binding.inLibraryBadge.badge.isVisible = false
    binding.duplicateInLibraryBadge.duplicateBadge.isVisible = false
}

/**
 * @param showDay prefix the subtitle with the expected day, for lists without day headings.
 */
internal fun bindUpcomingRow(
    binding: MangaListItemBinding,
    entry: UpcomingEntry,
    showDay: Boolean,
    onClick: (Manga) -> Unit,
) {
    val resources = binding.root.resources
    binding.title.text = entry.manga.title
    val interval = resources.getQuantityString(R.plurals.upcoming_interval, entry.intervalDays, entry.intervalDays)
    binding.subtitle.text =
        if (showDay) {
            val today = UpcomingAdapter.startOfDay(System.currentTimeMillis())
            val day =
                DateUtils.getRelativeTimeSpanString(
                    UpcomingAdapter.startOfDay(entry.expected),
                    today,
                    DateUtils.DAY_IN_MILLIS,
                )
            "$day · $interval"
        } else {
            interval
        }
    binding.coverThumbnail.dispose()
    binding.coverThumbnail.loadManga(entry.manga)
    binding.root.setOnClickListener { onClick(entry.manga) }
}
// 8SIX <--
