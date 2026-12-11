package eu.kanade.tachiyomi.ui.recents.upcoming

import android.view.LayoutInflater
import android.view.View
import androidx.core.view.isVisible
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.databinding.UpcomingControllerBinding
import eu.kanade.tachiyomi.ui.base.controller.BaseController
import eu.kanade.tachiyomi.ui.manga.MangaDetailsController
import eu.kanade.tachiyomi.util.view.scrollViewWith
import eu.kanade.tachiyomi.util.view.withFadeTransaction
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

    override fun getTitle(): String? = view?.context?.getString(R.string.upcoming)

    override fun createBinding(inflater: LayoutInflater) = UpcomingControllerBinding.inflate(inflater)

    override fun onViewCreated(view: View) {
        super.onViewCreated(view)
        scrollViewWith(binding.upcomingRecycler, padBottom = true)
        adapter =
            UpcomingAdapter(preferences.outlineOnCovers().get()) { manga ->
                router.pushController(MangaDetailsController(manga).withFadeTransaction())
            }
        binding.upcomingRecycler.layoutManager = LinearLayoutManagerAccurateOffset(view.context)
        binding.upcomingRecycler.adapter = adapter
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
                    val mangas = db.getFavoriteMangas().executeAsBlocking()
                    val ids = mangas.mapNotNull { it.id }
                    // Stay under SQLite's limit on query parameters
                    val chapters: Map<Long, List<Chapter>> =
                        ids
                            .chunked(500)
                            .flatMap { db.getChapters(it).executeAsBlocking() }
                            .groupBy { it.manga_id!! }
                    UpcomingEntries.build(mangas, chapters, System.currentTimeMillis())
                }
            adapter?.submit(entries)
            if (entries.isEmpty()) {
                binding.emptyView.show(R.drawable.ic_calendar_text_outline_24dp, R.string.no_upcoming_series)
            } else {
                binding.emptyView.hide()
            }
            binding.upcomingRecycler.isVisible = entries.isNotEmpty()
        }
    }
}
// 8SIX <--
