package eu.kanade.tachiyomi.widget

import android.content.Intent
import android.view.ContextThemeWrapper
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.main.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SortTextViewTest {
    @Test
    fun sortStatesAreExposedOnTheClickableControl() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val intent = Intent(instrumentation.targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val activity = instrumentation.startActivitySync(intent)
        try {
            instrumentation.runOnMainSync {
                val context = ContextThemeWrapper(activity, R.style.Theme_Tachiyomi)
                val view = SortTextView(context, null)
                view.text = "Chapter number"
                activity.addContentView(view, FrameLayout.LayoutParams(400, 120))

                assertEquals("Chapter number", view.findViewById<TextView>(R.id.text_view).text.toString())
                assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO, view.findViewById<View>(R.id.sort_image_view).importantForAccessibility)
                assertTrue(view.createAccessibilityNodeInfo().isClickable)
                assertEquals(context.getString(R.string.sort_not_selected), view.createAccessibilityNodeInfo().stateDescription.toString())

                view.performClick()
                assertEquals(context.getString(R.string.descending), view.createAccessibilityNodeInfo().stateDescription.toString())
                view.performClick()
                assertEquals(context.getString(R.string.ascending), view.createAccessibilityNodeInfo().stateDescription.toString())
                view.state = SortTextView.State.NONE
                assertEquals(context.getString(R.string.sort_not_selected), view.createAccessibilityNodeInfo().stateDescription.toString())
            }
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }
}
