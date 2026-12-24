package eu.kanade.tachiyomi.core.data.migration

/** What the app knows about sources beyond the library: which are obsolete and what each is called. */
data class MigrationSourceFacts(
    val obsoleteIds: () -> Set<Long> = { emptySet() },
    val names: MigrationSourceNames = MigrationSourceNames.None,
)
