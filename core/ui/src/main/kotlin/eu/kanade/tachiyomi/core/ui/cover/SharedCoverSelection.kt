package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * The tile touched last. Only its cover joins the shared transition, so a list of covers costs nothing more to scroll
 * and a work shown twice still has one tile to leave from. It outlives the page, for the way back.
 */
class SharedCoverSelection {
    var touched by mutableStateOf<SharedCoverKey?>(null)

    /** The origin of the touched tile of [work], for the route that opens it; [fallback] when no tile was touched. */
    fun originOf(
        work: WorkKey,
        fallback: String,
    ): String = touched?.takeIf { key -> key.work == work }?.origin ?: fallback
}

/** Set by the shell around its pages; null where covers do not move. */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage")
val LocalSharedCoverSelection = staticCompositionLocalOf<SharedCoverSelection?> { null }
