package eu.kanade.tachiyomi.extension.update

import eu.kanade.tachiyomi.extension.ExtensionUpdateCheck
import eu.kanade.tachiyomi.extension.ExtensionUpdateCheckKey

class ExtensionUpdateChecker(
    private val source: ExtensionUpdateSource,
    private val store: NotifiedUpdatesStore,
    private val notifier: ExtensionUpdateNotifier,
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
        val isPosted = result.toNotify.isNotEmpty() && notifier.notify(result.toNotify)

        // A user who denied notifications must still hear about these updates after allowing them.
        val unannounced =
            if (isPosted) {
                emptySet()
            } else {
                result.toNotify.mapTo(mutableSetOf()) {
                    ExtensionUpdateCheckKey(it.pkgName, it.versionCode)
                }
            }

        val stored = result.notified - unannounced

        if (stored != previous) {
            store.write(stored)
        }

        return ExtensionUpdateRunResult.Done
    }
}
