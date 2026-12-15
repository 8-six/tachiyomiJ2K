package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable

@Immutable
data class MigrationConflictRow(
    val kind: MigrationConflictKind,
    val number: String? = null,
    val target: String? = null,
    val count: Int = 0,
)
