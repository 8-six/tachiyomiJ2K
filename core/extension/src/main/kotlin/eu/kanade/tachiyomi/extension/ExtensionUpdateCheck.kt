package eu.kanade.tachiyomi.extension

/** The decision part of the background update check. Fetching, storage and notifications stay outside. */
object ExtensionUpdateCheck {
    /**
     * [untrustedPackages] wait for a trust decision. Their code did not load, so an update is no use yet. [notified]
     * holds the keys stored by the previous check.
     */
    fun check(
        installed: List<LoadedExtension>,
        available: List<AvailableExtension>,
        untrustedPackages: Set<String>,
        notified: Set<ExtensionUpdateCheckKey>,
    ): ExtensionUpdateCheckResult {
        // An empty list means a failed fetch or no enabled repository: it must not clear the stored keys.
        if (available.isEmpty()) {
            return ExtensionUpdateCheckResult(pending = emptyList(), toNotify = emptyList(), notified = notified)
        }

        val offered =
            available
                .filter { LibCompatibility.classify(it.libVersion) == LibCompatClass.Supported }
                .newestPerPackage()
                .associateBy { it.pkgName }

        val pending =
            installed
                .filter { it.pkgName !in untrustedPackages }
                .mapNotNull { extension ->
                    offered[extension.pkgName]?.takeIf { it.isUpdateFor(extension.versionCode, extension.libVersion) }
                }

        return ExtensionUpdateCheckResult(
            pending = pending,
            toNotify = pending.filter { it.key() !in notified },
            notified = pending.mapTo(mutableSetOf()) { it.key() },
        )
    }

    private fun AvailableExtension.key() = ExtensionUpdateCheckKey(pkgName, versionCode)
}
