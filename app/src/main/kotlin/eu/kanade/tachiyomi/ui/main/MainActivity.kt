package eu.kanade.tachiyomi.ui.main

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import eu.kanade.tachiyomi.App
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.ui.navigation.TachiNavDisplay

/** The launcher activity. Keep its name: icon packs match `eu.kanade.tachiyomi.ui.main.MainActivity`. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val graph = (application as App).graph

        setContent {
            TachiTheme {
                TachiNavDisplay(graph = graph)
            }
        }
    }
}
