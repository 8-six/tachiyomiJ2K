package eu.kanade.tachiyomi.extension

sealed interface InstallFailure {
    /** The package name is not a plain dotted identifier, so no file name is derived from it. */
    data object InvalidPackageName : InstallFailure

    data class TooLarge(
        val maxBytes: Long,
    ) : InstallFailure

    data class DownloadFailed(
        val cause: Throwable,
    ) : InstallFailure

    data object NotAnExtension : InstallFailure

    data object NotSigned : InstallFailure

    data class PackageMismatch(
        val expected: String,
        val actual: String,
    ) : InstallFailure

    data class VersionTooOld(
        val expectedAtLeast: Long,
        val actual: Long,
    ) : InstallFailure

    data class Rejected(
        val reason: PrivateInstallRejection,
    ) : InstallFailure

    /** The system installer refused the package. [message] is the text it gave, if any. */
    data class SystemRefused(
        val status: Int,
        val message: String?,
    ) : InstallFailure

    /**
     * The system blocked the install, usually because the app may not install unknown apps. The user must allow it in
     * the app's install unknown apps setting. [message] is the text the system gave, if any.
     */
    data class UnknownSourcesNotAllowed(
        val message: String?,
    ) : InstallFailure

    /** The user did not confirm the system install before the confirmation timeout elapsed. */
    data object ConfirmationTimeout : InstallFailure
}
