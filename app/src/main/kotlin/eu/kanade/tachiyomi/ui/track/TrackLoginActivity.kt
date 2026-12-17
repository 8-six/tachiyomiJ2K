package eu.kanade.tachiyomi.ui.track

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import eu.kanade.tachiyomi.App
import eu.kanade.tachiyomi.feature.tracking.TrackingGraph
import eu.kanade.tachiyomi.ui.main.MainActivity

/**
 * Catches the trackers' OAuth redirects, as J2K's login activities did, one for all of them. The login finishes in the
 * background and the app comes back to the screen that started it, which shows the outcome.
 */
class TrackLoginActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        intent?.dataString?.let { redirect ->
            ((application as App).graph as TrackingGraph).trackerLoginSessions.complete(redirect)
        }

        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        )
        finish()
    }
}
