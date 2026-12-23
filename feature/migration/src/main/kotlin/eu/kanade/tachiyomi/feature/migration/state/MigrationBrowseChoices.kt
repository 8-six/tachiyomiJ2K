package eu.kanade.tachiyomi.feature.migration.state

/** What Browse shows, for the source list and its "match" actions. A null [enabledLanguages] keeps every language. */
data class MigrationBrowseChoices(
    val enabledLanguages: Set<String>? = null,
    val hiddenIds: Set<Long> = emptySet(),
    val pinnedIds: Set<Long> = emptySet(),
)
