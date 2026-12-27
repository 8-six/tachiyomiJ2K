package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

private const val SHEET = "tachi.sheet"

/** Marks a route that draws its own bottom sheet, so the page under it stays where it is. */
internal val SheetMetadata: Map<String, Any> = mapOf(SHEET to true)

internal val NavEntry<NavKey>.isSheet: Boolean
    get() = SHEET in metadata

/** The page the user sees, under any sheet. */
internal fun List<NavKey>.shownPage(): NavKey? = lastOrNull { route -> route !is MigrationRoute }

/** Shows an entry marked with [SheetMetadata] over the page before it. */
internal class SheetSceneStrategy : SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        val pages = entries.dropLast(1)

        return entries.lastOrNull()?.takeIf { entry -> entry.isSheet && pages.isNotEmpty() }?.let { entry ->
            SheetScene(entry = entry, pages = pages)
        }
    }
}
