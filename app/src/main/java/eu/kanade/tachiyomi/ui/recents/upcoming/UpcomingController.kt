package eu.kanade.tachiyomi.ui.recents.upcoming

import android.view.LayoutInflater
import android.view.View
import androidx.core.view.isVisible
import com.pushtorefresh.storio.sqlite.queries.RawQuery
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.database.tables.ChapterTable
import eu.kanade.tachiyomi.data.database.tables.MangaTable
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.databinding.UpcomingControllerBinding
import eu.kanade.tachiyomi.source.model.SManga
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

    override fun getTitle(): String? = resources?.getString(R.string.upcoming)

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
                    val mangas = db.getFavoriteMangas().executeAsBlocking().filter { it.status == SManga.ONGOING }
                    UpcomingEntries.build(mangas, ongoingUploadDates(), System.currentTimeMillis())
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

    /**
     * Only the two columns the estimate needs, for ongoing library series: loading full chapter
     * objects for a whole library would allocate hundreds of thousands of them.
     */
    private fun ongoingUploadDates(): Map<Long, List<Long>> {
        val query =
            RawQuery
                .builder()
                .query(
                    """
                    SELECT C.${ChapterTable.COL_MANGA_ID}, C.${ChapterTable.COL_DATE_UPLOAD}
                    FROM ${ChapterTable.TABLE} C
                    JOIN ${MangaTable.TABLE} M ON M.${MangaTable.COL_ID} = C.${ChapterTable.COL_MANGA_ID}
                    WHERE M.${MangaTable.COL_FAVORITE} = 1
                    AND M.${MangaTable.COL_STATUS} = ${SManga.ONGOING}
                    AND C.${ChapterTable.COL_DATE_UPLOAD} > 0
                    """.trimIndent(),
                ).build()
        val result = HashMap<Long, MutableList<Long>>()
        db.lowLevel().rawQuery(query).use { cursor ->
            while (cursor.moveToNext()) {
                result.getOrPut(cursor.getLong(0)) { ArrayList() }.add(cursor.getLong(1))
            }
        }
        return result
    }
}
// 8SIX <--
