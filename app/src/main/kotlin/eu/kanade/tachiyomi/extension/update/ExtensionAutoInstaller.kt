package eu.kanade.tachiyomi.extension.update

import eu.kanade.tachiyomi.extension.AvailableExtension

/** J2K's automatic extension updates, which the background check runs before it notifies. */
fun interface ExtensionAutoInstaller {
    /** Installs what the auto-update setting allows now from [pending] and returns the package names it updated. */
    suspend fun installAllowed(pending: List<AvailableExtension>): Set<String>
}
