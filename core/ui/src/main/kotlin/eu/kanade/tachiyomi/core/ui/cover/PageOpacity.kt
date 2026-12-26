package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/** How much of a page shows while it comes or goes. */
@Stable
class PageOpacity {
    /** 1 at rest. Read it where the page is drawn. */
    var value: () -> Float by mutableStateOf({ 1f })
}

/** The opacity of the page a part is on. */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Set once per page by the shell.
val LocalPageOpacity = staticCompositionLocalOf<PageOpacity?> { null }
