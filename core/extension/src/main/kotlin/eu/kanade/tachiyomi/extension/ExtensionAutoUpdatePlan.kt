package eu.kanade.tachiyomi.extension

/**
 * [install] holds the updates to install in this run. [isWaitingForUnmetered] is true when updates could install but
 * the connection is metered and the user allows them only over Wi-Fi, so the check should run again once it is not.
 */
data class ExtensionAutoUpdatePlan(
    val install: List<AvailableExtension>,
    val isWaitingForUnmetered: Boolean,
)
