package eu.kanade.tachiyomi.core.data.migration

/**
 * J2K's pre-migration options for a search. [query] replaces the work title ("Search manually"), [sourceIds] keeps
 * the picked target sources in their order (null: every installed source of the kind) and [isMostChapters] is
 * "Use source with the most chapters (slower)" instead of "Use first source with alternative".
 */
data class MigrationSearchOptions(
    val query: String? = null,
    val sourceIds: List<Long>? = null,
    val isMostChapters: Boolean = false,
)
