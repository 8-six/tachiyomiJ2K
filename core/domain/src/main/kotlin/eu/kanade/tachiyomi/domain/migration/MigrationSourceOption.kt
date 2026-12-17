package eu.kanade.tachiyomi.domain.migration

/** An installed source the user can pick as a migration target. */
data class MigrationSourceOption(
    val id: Long,
    val name: String,
    val language: String = "",
)
