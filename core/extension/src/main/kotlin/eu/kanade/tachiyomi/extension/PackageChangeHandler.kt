package eu.kanade.tachiyomi.extension

import android.content.Intent

/**
 * Turns a package broadcast into a [PackageChangeListener] call. It holds no Android state, so tests call it directly.
 *
 * It does not check the extension feature: that needs the package, which a removal no longer has. The listener ignores
 * a package that is not an extension ([ExtensionManager] does).
 */
class PackageChangeHandler(
    private val listener: PackageChangeListener,
) {
    suspend fun handle(
        action: String?,
        pkgName: String?,
        isReplacing: Boolean,
    ) {
        if (pkgName.isNullOrEmpty()) {
            return
        }

        when (action) {
            // An update sends REMOVED, ADDED (both with EXTRA_REPLACING) and then REPLACED. Only REPLACED counts.
            Intent.ACTION_PACKAGE_ADDED -> if (!isReplacing) listener.onPackageAdded(pkgName)

            Intent.ACTION_PACKAGE_REPLACED -> listener.onPackageReplaced(pkgName)

            Intent.ACTION_PACKAGE_REMOVED -> if (!isReplacing) listener.onPackageRemoved(pkgName)
        }
    }
}
