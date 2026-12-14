package eu.kanade.tachiyomi.extension

sealed interface PrivateInstallResult {
    data class Installed(
        val pkgName: String,
        val isReplacement: Boolean,
    ) : PrivateInstallResult

    data class Rejected(
        val reason: PrivateInstallRejection,
    ) : PrivateInstallResult
}
