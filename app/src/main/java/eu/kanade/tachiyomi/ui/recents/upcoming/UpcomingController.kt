package eu.kanade.tachiyomi.ui.recents.upcoming

import android.view.LayoutInflater
import android.view.View
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearSmoothScroller
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.databinding.UpcomingControllerBinding
import eu.kanade.tachiyomi.ui.base.controller.BaseController
import eu.kanade.tachiyomi.ui.manga.MangaDetailsController
import eu.kanade.tachiyomi.util.view.GroupedRowDivider
import eu.kanade.tachiyomi.util.view.activityBinding
import eu.kanade.tachiyomi.util.view.scrollViewWith
import eu.kanade.tachiyomi.util.view.withFadeTransaction
import eu.kanade.tachiyomi.widget.EmptyView
import eu.kanade.tachiyomi.widget.LinearLayoutManagerAccurateOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uy.kohesive.injekt.injectLazy

// 8SIX -->

/**
 * Library series grouped by the day their next chapter is expected, estimated from each series' own
 * release history (see [eu.kanade.tachiyomi.util.chapter.ReleasePrediction]). Sources do not
 * announce release dates, so every date here is a guess.
 */
class UpcomingController : BaseController<UpcomingControllerBinding>() {
    private val db: DatabaseHelper by injectLazy()
    private val preferences: PreferencesHelper by injectLazy()

    private var adapter: UpcomingAdapter? = null

    override fun getTitle(): String? = resources?.getString(R.string.upcoming)

    override fun createBinding(inflater: LayoutInflater) = UpcomingControllerBinding.inflate(inflater)

    override fun onViewCreated(view: View) {
        super.onViewCreated(view)
        scrollViewWith(binding.upcomingRecycler, padBottom = true)
        adapter =
            UpcomingAdapter(preferences.outlineOnCovers().get(), preferences.uniformGrid().get()) { manga ->
                router.pushController(MangaDetailsController(manga).withFadeTransaction())
            }
        // 8SIX: a tap on a calendar day scrolls its series to the top
        adapter?.onDayClick = { date ->
            adapter?.selectedDay = date
            val position = adapter?.positionOf(date) ?: -1
            if (position >= 0) {
                val scroller =
                    object : LinearSmoothScroller(view.context) {
                        override fun getVerticalSnapPreference() = SNAP_TO_START
                    }
                scroller.targetPosition = position
                binding.upcomingRecycler.layoutManager?.startSmoothScroll(scroller)
            }
        }
        binding.upcomingRecycler.layoutManager = LinearLayoutManagerAccurateOffset(view.context)
        binding.upcomingRecycler.setHasFixedSize(true)
        binding.upcomingRecycler.adapter = adapter
        // The same gaps between a day's cards as between the cards of a Recents section
        binding.upcomingRecycler.addItemDecoration(
            GroupedRowDivider(view.context, isGroupedRow = { it.itemViewType == UpcomingAdapter.TYPE_SERIES }),
        )
        load()
    }

    override fun onDestroyView(view: View) {
        adapter = null
        super.onDestroyView(view)
    }

    private fun load() {
        viewScope.launch {
            val entries =
                withContext(Dispatchers.IO) {
                    UpcomingEntries.load(db, System.currentTimeMillis())
                }
            adapter?.submit(entries)
            if (entries.isEmpty()) {
                binding.emptyView.show(
                    R.drawable.ic_calendar_text_outline_24dp,
                    R.string.no_upcoming_series,
                    listOf(
                        EmptyView.Action(R.string.open_library) {
                            val nav = activityBinding?.let { it.bottomNav ?: it.sideNav }
                            nav?.selectedItemId = R.id.nav_library
                        },
                    ),
                )
            } else {
                binding.emptyView.hide()
            }
            binding.upcomingRecycler.isVisible = entries.isNotEmpty()
        }
    }
}
// 8SIX <--
