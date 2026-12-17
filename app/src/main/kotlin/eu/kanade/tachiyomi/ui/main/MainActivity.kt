package eu.kanade.tachiyomi.ui.main

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import eu.kanade.tachiyomi.App
import eu.kanade.tachiyomi.locale.AppLocale

class MainActivity : ComponentActivity() {
    private val destinationRequests = MainDestinationRequests()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrapBaseContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val graph = (application as App).graph

        // A recreated activity keeps its back stack; only a fresh start follows the intent.
        if (savedInstanceState == null) handleIntent(intent)

        setContent {
            MainScreen(graph = graph, destinationRequests = destinationRequests)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        destinationForAction(intent.action)?.let(destinationRequests::request)
    }
}
