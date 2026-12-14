package eu.kanade.tachiyomi.extension.update

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.extension.ExtensionManager

@ContributesBinding(AppScope::class)
@Inject
class ManagerExtensionUpdateSource(
    private val manager: ExtensionManager,
) : ExtensionUpdateSource {
    // A worker can start in a fresh process before anything loaded the installed extensions.
    override suspend fun load(): ExtensionUpdateInput {
        manager.reloadInstalled()

        val failures = manager.refreshAvailable()
        val available = manager.available.value

        return ExtensionUpdateInput(
            installed = manager.installed.value,
            available = available,
            untrustedPackages = manager.untrusted.value.mapTo(mutableSetOf()) { it.pkgName },
            isFetchFailed = failures.isNotEmpty() && available.isEmpty(),
        )
    }
}
