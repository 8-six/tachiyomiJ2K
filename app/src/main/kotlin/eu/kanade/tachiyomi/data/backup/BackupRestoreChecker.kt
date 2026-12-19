package eu.kanade.tachiyomi.data.backup

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.backup.BackupContents
import eu.kanade.tachiyomi.core.backup.BackupRestoreCheck
import eu.kanade.tachiyomi.core.backup.check
import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.tracking.state.TrackerCatalog
import eu.kanade.tachiyomi.source.local.LocalSource

/**
 * J2K's `BackupFileValidator` lists: sources no extension or plugin provides, and trackers the user is not logged in
 * to. Local and merged entries need no extension, so they never count as missing.
 */
@Inject
class BackupRestoreChecker(
    private val registry: SourceRegistry,
    private val trackers: TrackerCatalog,
) {
    fun check(contents: BackupContents): BackupRestoreCheck =
        contents.check(
            isSourceInstalled = { sourceId ->
                sourceId == LocalSource.ID || sourceId == MERGED_SOURCE_ID || registry.get(sourceId) != null
            },
            loggedOutTrackerName = { syncId -> trackers.service(syncId)?.takeUnless { it.isLogged }?.name },
        )
}
