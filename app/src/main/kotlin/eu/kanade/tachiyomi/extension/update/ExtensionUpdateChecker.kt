package eu.kanade.tachiyomi.extension.update

import eu.kanade.tachiyomi.extension.ExtensionUpdateCheck
import eu.kanade.tachiyomi.extension.ExtensionUpdateCheckKey

class ExtensionUpdateChecker(
    private val source: ExtensionUpdateSource,
    private val store: NotifiedUpdatesStore,
    private val notifier: ExtensionUpdateNotifier,
    private val autoInstaller: ExtensionAutoInstaller = ExtensionAutoInstaller { emptySet() },
) {
    suspend fun run(): ExtensionUpdateRunResult {
        val input = source.load()

        if (input.isFetchFailed) {
            return ExtensionUpdateRunResult.Retry
        }

        val previous = store.read()
        val result =
            ExtensionUpdateCheck.check(
                installed = input.installed,
                available = input.available,
                untrustedPackages = input.untrustedPackages,
                notified = previous,
            )
        // As in J2K, an update that installed by itself is not announced; one that failed still is.
        val updated = if (result.pending.isEmpty()) emptySet() else autoInstaller.installAllowed(result.pending)
        val toNotify = result.toNotify.filter { update -> update.pkgName !in updated }
        val isPosted = toNotify.isNotEmpty() && notifier.notify(toNotify)

        // A user who denied notifications must still hear about these updates after allowing them.
        val unannounced =
            if (isPosted) {
                emptySet()
            } else {
                toNotify.mapTo(mutableSetOf()) { update -> ExtensionUpdateCheckKey(update.pkgName, update.versionCode) }
            }

        val stored = result.notified - unannounced

        if (stored != previous) {
            store.write(stored)
        }

        return ExtensionUpdateRunResult.Done
    }
}
