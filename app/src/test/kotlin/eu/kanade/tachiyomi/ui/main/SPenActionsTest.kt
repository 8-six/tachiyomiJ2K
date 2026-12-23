package eu.kanade.tachiyomi.ui.main

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import eu.kanade.tachiyomi.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.xmlpull.v1.XmlPullParser

private const val REMOTE_ACTION = "com.samsung.android.support.REMOTE_ACTION"

@RunWith(RobolectricTestRunner::class)
class SPenActionsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `the activity with the reader declares J2K's S Pen actions`() {
        val manager = context.packageManager
        val info =
            manager.getActivityInfo(ComponentName(context, MainActivity::class.java), PackageManager.GET_META_DATA)
        val handlers = manager.queryIntentActivities(Intent(REMOTE_ACTION).setPackage(context.packageName), 0)

        assertEquals(R.xml.s_pen_actions, info.metaData.getInt(REMOTE_ACTION))
        assertTrue(handlers.any { it.activityInfo.name == MainActivity::class.java.name })
    }

    // The keys the reader binds, and BACK for the system.
    @Test
    fun `the actions press J2K's keys`() {
        val keys = mutableListOf<String>()

        context.resources.getXml(R.xml.s_pen_actions).use { parser ->
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG && parser.name == "action") {
                    keys += parser.getAttributeValue(null, "trigger_key")
                }
            }
        }

        assertEquals(listOf("E", "Q", "BACK", "R", "L"), keys)
    }
}
