package eu.kanade.tachiyomi.core.backup

/** What a backup holds that a restore depends on, read before restoring as J2K's `BackupFileValidator`. */
data class BackupContents(
    val workCount: Int,
    /** Every source the backup's works use, with the name the backup stored; blank when it stored none. */
    val sources: Map<Long, String>,
    /** The `sync_id` of every tracker the backup's works are tracked with. */
    val trackerIds: Set<Int>,
)

/**
 * J2K's restore check: the sources that are not installed, by the name the backup stored (or the id when it has
 * none), and the trackers the user is not logged in to, by [loggedOutTrackerName]; both sorted as J2K lists them.
 */
fun BackupContents.check(
    isSourceInstalled: (Long) -> Boolean,
    loggedOutTrackerName: (Int) -> String?,
): BackupRestoreCheck =
    BackupRestoreCheck(
        missingSources =
            sources
                .filterKeys { sourceId -> !isSourceInstalled(sourceId) }
                .map { (sourceId, name) -> name.ifBlank { sourceId.toString() } }
                .sorted(),
        missingTrackers =
            trackerIds
                .asSequence()
                .mapNotNull(loggedOutTrackerName)
                .distinct()
                .sorted()
                .toList(),
    )
