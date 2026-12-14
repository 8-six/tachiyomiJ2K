package eu.kanade.tachiyomi.extension

import java.io.File

/** Reads a downloaded APK and checks it is the extension that the repository announced. */
class InstallerApkVerifier(
    private val packages: ExtensionPackages,
) {
    /** The package must be named [expectedPkgName], be signed, and have a version of at least [minVersionCode]. */
    fun verify(
        file: File,
        expectedPkgName: String,
        minVersionCode: Long,
    ): InstallerVerification {
        val candidate = packages.archive(file)

        val failure =
            when {
                candidate == null -> {
                    InstallFailure.NotAnExtension
                }

                candidate.pkgName != expectedPkgName -> {
                    InstallFailure
                        .PackageMismatch(expected = expectedPkgName, actual = candidate.pkgName)
                }

                candidate.signers.isEmpty() -> {
                    InstallFailure.NotSigned
                }

                candidate.versionCode < minVersionCode -> {
                    InstallFailure
                        .VersionTooOld(expectedAtLeast = minVersionCode, actual = candidate.versionCode)
                }

                else -> {
                    null
                }
            }

        return if (failure == null) {
            InstallerVerification.Verified(requireNotNull(candidate))
        } else {
            InstallerVerification.Rejected(failure)
        }
    }
}
