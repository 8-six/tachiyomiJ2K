package eu.kanade.tachiyomi.feature.migration.state

import androidx.compose.runtime.Immutable

@Immutable
data class MigrationSourceRow(
    val id: Long,
    val name: String,
    val language: String = "",
)
