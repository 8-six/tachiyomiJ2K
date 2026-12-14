package eu.kanade.tachiyomi.extension

sealed interface InstallerVerification {
    data class Verified(
        val extension: ExtensionPackage,
    ) : InstallerVerification

    data class Rejected(
        val reason: InstallFailure,
    ) : InstallerVerification
}
