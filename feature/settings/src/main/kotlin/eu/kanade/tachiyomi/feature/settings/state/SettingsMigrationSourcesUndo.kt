package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** A snackbar after "Match pinned/enabled sources"; [previous] is what Undo puts back. */
@Immutable
data class SettingsMigrationSourcesUndo(
    val id: Long,
    val previous: String,
)
