package eu.kanade.tachiyomi.core.data.migration

/**
 * The names sources are known by when their extension is not installed: seen while it was, listed by a repository, or
 * carried by a restored backup.
 */
interface MigrationSourceNames {
    fun name(sourceId: Long): String?

    fun remember(names: Map<Long, String>)

    object None : MigrationSourceNames {
        override fun name(sourceId: Long): String? = null

        override fun remember(names: Map<Long, String>) = Unit
    }
}
