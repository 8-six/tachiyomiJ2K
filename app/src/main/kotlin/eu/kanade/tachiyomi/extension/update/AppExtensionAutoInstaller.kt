package eu.kanade.tachiyomi.extension.update

import eu.kanade.tachiyomi.extension.AvailableExtension
import eu.kanade.tachiyomi.extension.ExtensionAutoUpdate
import eu.kanade.tachiyomi.extension.ExtensionAutoUpdateMode

/**
 * Reads the device each run, so a changed setting, installer or connection applies to the next check. Updates install
 * one at a time, as J2K's installer job does, and a failed one is left to the update notification.
 */
class AppExtensionAutoInstaller(
    private val mode: () -> ExtensionAutoUpdateMode,
    private val canInstallSilently: () -> Boolean,
    private val isMetered: () -> Boolean,
    private val canUpdate: (pkgName: String) -> Boolean,
    private val install: suspend (AvailableExtension) -> Boolean,
    private val retryWhenUnmetered: () -> Unit,
) : ExtensionAutoInstaller {
    override suspend fun installAllowed(pending: List<AvailableExtension>): Set<String> {
        val plan =
            ExtensionAutoUpdate.plan(
                pending = pending,
                mode = mode(),
                canInstallSilently = canInstallSilently(),
                isMetered = isMetered(),
                canUpdate = canUpdate,
            )

        if (plan.isWaitingForUnmetered) {
            retryWhenUnmetered()
        }

        return plan.install
            .filter { extension -> install(extension) }
            .mapTo(mutableSetOf()) { extension -> extension.pkgName }
    }
}
