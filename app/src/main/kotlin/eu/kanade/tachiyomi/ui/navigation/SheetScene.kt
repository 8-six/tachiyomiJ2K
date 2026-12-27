package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.OverlayScene

/** A sheet's [entry] over the [pages] before it. */
internal data class SheetScene(
    private val entry: NavEntry<NavKey>,
    private val pages: List<NavEntry<NavKey>>,
) : OverlayScene<NavKey> {
    override val key: Any = entry.contentKey

    override val entries: List<NavEntry<NavKey>> = listOf(entry)

    override val previousEntries: List<NavEntry<NavKey>> = pages

    override val overlaidEntries: List<NavEntry<NavKey>> = pages

    override val content: @Composable () -> Unit = { entry.Content() }
}
