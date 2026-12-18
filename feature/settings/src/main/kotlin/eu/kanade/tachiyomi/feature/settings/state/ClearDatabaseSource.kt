package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** A source with works outside the library; [isInstalled] is false for J2K's stub (uninstalled) sources. */
@Immutable
data class ClearDatabaseSource(
    val id: Long,
    val name: String,
    val works: Long,
    val isInstalled: Boolean,
)
