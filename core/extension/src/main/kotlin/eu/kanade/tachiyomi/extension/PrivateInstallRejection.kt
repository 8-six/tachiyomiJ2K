package eu.kanade.tachiyomi.extension

sealed interface PrivateInstallRejection {
    data object NotAnExtension : PrivateInstallRejection

    data object InvalidPackageName : PrivateInstallRejection

    data object NotSigned : PrivateInstallRejection

    data object Downgrade : PrivateInstallRejection

    data object SignerMismatch : PrivateInstallRejection

    data class CopyFailed(
        val cause: Throwable,
    ) : PrivateInstallRejection
}
