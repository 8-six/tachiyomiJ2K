package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder

/**
 * The tab pages, kept composed while another page lies over them. The display drops a page it does not show, and
 * composing a library again on the way back took one frame of 40 ms on a Moto G53.
 */
@Stable
internal class KeptTabs(
    val states: SaveableStateHolder,
) {
    val pages = mutableStateListOf<KeptTab>()

    fun find(key: Any): KeptTab? = pages.firstOrNull { tab -> tab.key == key }

    /** For a page that left the back stack: it starts afresh the next time. */
    fun drop(key: Any) {
        if (pages.removeAll { tab -> tab.key == key }) states.removeState(key)
    }
}

@Composable
internal fun rememberKeptTabs(): KeptTabs {
    val states = rememberSaveableStateHolder()

    return remember(states) { KeptTabs(states) }
}
