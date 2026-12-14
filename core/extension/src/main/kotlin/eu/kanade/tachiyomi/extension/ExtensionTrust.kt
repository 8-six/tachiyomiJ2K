package eu.kanade.tachiyomi.extension

import java.util.concurrent.ConcurrentHashMap

/**
 * Decides whether an extension may run code in the app.
 *
 * An extension is trusted only when it has at least one signer and every signer is trusted. A signer is trusted when
 * the user trusted a package with it, or when the app installed a package with it. A package signed by a trusted
 * signer and an unknown one stays untrusted.
 */
class ExtensionTrust(
    private val store: TrustedExtensionStore,
) {
    private val trustedSigners: MutableSet<String> = ConcurrentHashMap.newKeySet()

    fun isTrusted(
        extension: ExtensionPackage,
        isInstalledByApp: Boolean,
    ): Boolean {
        val signers = extension.signers

        return when {
            signers.isEmpty() -> {
                false
            }

            isInstalledByApp || store.isTrusted(extension.pkgName, extension.versionCode, signers) -> {
                trustedSigners.addAll(signers)
                true
            }

            else -> {
                trustedSigners.containsAll(signers)
            }
        }
    }

    fun trust(extension: ExtensionPackage) {
        if (extension.signers.isEmpty()) return

        store.trust(extension.pkgName, extension.versionCode, extension.signers)
        trustedSigners.addAll(extension.signers)
    }

    fun revokeAll() {
        store.revokeAll()
        trustedSigners.clear()
    }
}
