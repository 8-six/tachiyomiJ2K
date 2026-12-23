package eu.kanade.tachiyomi.data.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import eu.kanade.tachiyomi.App

/** The tap on the incognito notification. */
class IncognitoOffReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val preferences = (context.applicationContext as App).graph.preferences

        preferences.incognitoMode().set(false)
    }
}
