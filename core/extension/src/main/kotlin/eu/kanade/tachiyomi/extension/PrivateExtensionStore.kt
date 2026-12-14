package eu.kanade.tachiyomi.extension

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Extension APKs the app keeps in its own directory, one `<package>.ext` file each. */
class PrivateExtensionStore(
    private val directory: File,
) {
    fun file(pkgName: String): File {
        require(PACKAGE_NAME.matches(pkgName)) { "Invalid package name: $pkgName" }

        return File(directory, "$pkgName.$FILE_EXTENSION")
    }

    fun files(): List<File> =
        directory
            .listFiles()
            .orEmpty()
            .filter { it.isFile && it.extension == FILE_EXTENSION }

    fun uninstall(pkgName: String): Boolean = file(pkgName).delete()

    /**
     * Copies [source] into the directory and keeps the copy only when [packages] reads it as a signed extension that
     * may replace the installed one. The checks run on the copy, so changing [source] meanwhile has no effect.
     */
    fun install(
        source: File,
        packages: ExtensionPackages,
    ): PrivateInstallResult =
        try {
            directory.mkdirs()

            val staged = File.createTempFile("install", ".$STAGING_EXTENSION", directory)

            try {
                source.copyTo(staged, overwrite = true)
                staged.setReadOnly()
                replaceFromStaged(staged, packages)
            } finally {
                staged.delete()
            }
        } catch (e: IOException) {
            PrivateInstallResult.Rejected(PrivateInstallRejection.CopyFailed(e))
        }

    private fun replaceFromStaged(
        staged: File,
        packages: ExtensionPackages,
    ): PrivateInstallResult {
        val candidate = packages.archive(staged)
        val current = candidate?.let { packages.find(it.pkgName) }

        val rejection = rejectionFor(candidate, current)

        return if (rejection == null) {
            move(staged, requireNotNull(candidate), isReplacement = current != null)
        } else {
            PrivateInstallResult.Rejected(rejection)
        }
    }

    private fun rejectionFor(
        candidate: ExtensionPackage?,
        current: ExtensionPackage?,
    ): PrivateInstallRejection? =
        when {
            candidate == null -> PrivateInstallRejection.NotAnExtension
            !PACKAGE_NAME.matches(candidate.pkgName) -> PrivateInstallRejection.InvalidPackageName
            candidate.signers.isEmpty() -> PrivateInstallRejection.NotSigned
            current == null -> null
            candidate.versionCode < current.versionCode -> PrivateInstallRejection.Downgrade
            !candidate.signerHistory.containsAll(current.signerHistory) -> PrivateInstallRejection.SignerMismatch
            else -> null
        }

    private fun move(
        staged: File,
        candidate: ExtensionPackage,
        isReplacement: Boolean,
    ): PrivateInstallResult {
        Files.move(staged.toPath(), file(candidate.pkgName).toPath(), StandardCopyOption.REPLACE_EXISTING)

        return PrivateInstallResult.Installed(candidate.pkgName, isReplacement)
    }

    private companion object {
        const val FILE_EXTENSION = "ext"
        const val STAGING_EXTENSION = "part"
        val PACKAGE_NAME = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+")
    }
}
