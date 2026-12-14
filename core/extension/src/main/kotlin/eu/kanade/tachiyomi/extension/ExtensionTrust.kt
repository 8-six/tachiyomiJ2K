package eu.kanade.tachiyomi.extension

import java.util.concurrent.ConcurrentHashMap

/**
 * Decides whether an extension may run code in the app.
 *
 * An extension is trusted only when it has at least one signer and every signer is trusted. A signer is trusted when
 * the user trusted a package that only it signed, or when the app installed such a package. A package signed by a
 * trusted signer and an unknown one stays untrusted. A multi-signer package is trusted as a set and teaches no signer.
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
                learn(signers)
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
        learn(extension.signers)
    }

    fun revokeAll() {
        store.revokeAll()
        trustedSigners.clear()
    }

    // A multi-signer package was trusted as a set. One of its signers alone must not gain trust from it.
    private fun learn(signers: List<String>) {
        if (signers.size == 1) trustedSigners.add(signers.single())
    }
}
