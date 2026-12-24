package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.runtime.staticCompositionLocalOf

/** Where the cover that opened this details page was, so the header's can move from it; null when none did. */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Set once per page by its destination.
val LocalCoverOrigin = staticCompositionLocalOf<String?> { null }
