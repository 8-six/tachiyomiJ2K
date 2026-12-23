package eu.kanade.tachiyomi.core.data.migration

/**
 * J2K's pre-migration options for a search. [query] replaces the work title ("Search manually"), [sourceIds] keeps
 * the picked target sources in their order (null: every installed source of the kind), [isMostChapters] is
 * "Use source with the most chapters (slower)" instead of "Use first source with alternative" and
 * [extraSearchParams] is "Include extra search parameter when searching", added to the title of an automatic search.
 */
data class MigrationSearchOptions(
    val query: String? = null,
    val sourceIds: List<Long>? = null,
    val isMostChapters: Boolean = false,
    val extraSearchParams: String? = null,
)

/** What an automatic search sends: J2K asks with a straight apostrophe, which more sites match. */
internal fun MigrationSearchOptions.automaticQuery(title: String): String {
    val base = (query?.run { trim().ifEmpty { null } } ?: title).replace(oldValue = "’", newValue = "'")
    val extra = extraSearchParams?.trim().orEmpty()

    return if (extra.isEmpty()) base else "$base $extra"
}
