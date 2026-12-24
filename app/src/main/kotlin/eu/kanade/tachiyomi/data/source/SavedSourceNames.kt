package eu.kanade.tachiyomi.data.source

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.backup.BackupSourceNameProvider
import eu.kanade.tachiyomi.core.data.migration.MigrationSourceNames
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.extension.ExtensionManager

private const val KEY = "source_names"
private const val SEPARATOR = ':'

/**
 * The source names kept in the preferences as "id:name", so a source still has one after its extension is gone. J2K
 * asks only the repositories, which [listed] reads here too.
 */
@SingleIn(AppScope::class)
class SavedSourceNames(
    preferences: Preferences,
    private val listed: () -> Map<Long, String>,
) : MigrationSourceNames {
    private val saved = preferences.getStringSet(KEY, emptySet())

    @Inject
    constructor(preferences: Preferences, extensionManager: ExtensionManager) : this(
        preferences = preferences,
        listed = {
            extensionManager.available.value
                .flatMap { extension -> extension.sources }
                .associate { source -> source.id to source.name }
        },
    )

    override fun name(sourceId: Long): String? = read()[sourceId] ?: listed()[sourceId]

    @Synchronized
    override fun remember(names: Map<Long, String>) {
        val known = read()
        val merged = known + names.filterValues { name -> name.isNotBlank() }

        if (merged != known) saved.set(merged.mapTo(mutableSetOf()) { (id, name) -> "$id$SEPARATOR$name" })
    }

    /** The names a backup is written with, [installed] first; a restored backup's names are remembered. */
    fun backupProvider(installed: (Long) -> String?): BackupSourceNameProvider =
        object : BackupSourceNameProvider {
            override fun name(sourceId: Long): String? = installed(sourceId) ?: this@SavedSourceNames.name(sourceId)

            override fun remember(names: Map<Long, String>) = this@SavedSourceNames.remember(names)
        }

    private fun read(): Map<Long, String> {
        val entries =
            saved.get().mapNotNull { entry ->
                entry.substringBefore(SEPARATOR).toLongOrNull()?.let { id -> id to entry.substringAfter(SEPARATOR) }
            }

        return entries.toMap()
    }
}
