package eu.kanade.tachiyomi.ui.more.stats.details

import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.platform.app.InstrumentationRegistry
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.more.stats.details.StatsDetailsPresenter.Stats
import eu.kanade.tachiyomi.ui.more.stats.details.StatsDetailsPresenter.StatsData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StatsDetailsAdapterTest {
    @Test
    fun staleRowsAreIgnoredUntilSearchResultsAreRebound() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val activity =
            instrumentation.startActivitySync(
                Intent(instrumentation.targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        val adapter =
            StatsDetailsAdapter(
                activity,
                Stats.TAG,
                mutableListOf(StatsData(label = "Alpha", id = 1), StatsData(label = "Beta", id = 2)),
            )
        var clicked: Long? = null
        adapter.listener = StatsDetailsAdapter.OnItemClickedListener { id, _ -> clicked = id }
        lateinit var recycler: RecyclerView
        try {
            instrumentation.runOnMainSync {
                recycler = RecyclerView(activity)
                recycler.layoutManager = LinearLayoutManager(activity)
                recycler.adapter = adapter
                activity.addContentView(
                    recycler,
                    FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
                )
            }
            instrumentation.waitForIdleSync()
            instrumentation.runOnMainSync {
                val width = View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY)
                val height = View.MeasureSpec.makeMeasureSpec(1200, View.MeasureSpec.EXACTLY)
                recycler.measure(width, height)
                recycler.layout(0, 0, 800, 1200)
                val oldFirst = recycler.findViewHolderForAdapterPosition(0)
                val oldSecond = recycler.findViewHolderForAdapterPosition(1)
                assertNotNull(oldFirst)
                assertNotNull(oldSecond)
                adapter.filter("Beta")
                oldFirst!!.itemView.performClick()
                oldSecond!!.itemView.performClick()
                assertNull(clicked)
            }
            instrumentation.waitForIdleSync()
            instrumentation.runOnMainSync {
                val width = View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY)
                val height = View.MeasureSpec.makeMeasureSpec(1200, View.MeasureSpec.EXACTLY)
                recycler.measure(width, height)
                recycler.layout(0, 0, 800, 1200)
                val rebound = recycler.findViewHolderForAdapterPosition(0)
                assertNotNull(rebound)
                rebound!!.itemView.performClick()
                assertEquals(2L, clicked)
            }
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }
}
