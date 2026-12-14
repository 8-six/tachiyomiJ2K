package eu.kanade.tachiyomi.extension

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Extension APKs the app keeps in its own directory, one `<package>.ext` file each. A replaced file stays as
 * `<package>.prev` until the next replacement, so [rollback] can bring it back when the new one does not load.
 */
class PrivateExtensionStore(
    private val directory: File,
) {
    private val installLock = Any()

    fun file(pkgName: String): File = named(pkgName, FILE_EXTENSION)

    fun files(): List<File> =
        directory
            .listFiles()
            .orEmpty()
            .filter { it.isFile && it.extension == FILE_EXTENSION }

    fun uninstall(pkgName: String): Boolean {
        val isDeleted = file(pkgName).delete()

        named(pkgName, PREVIOUS_EXTENSION).delete()
        named(pkgName, FAILED_EXTENSION).delete()

        return isDeleted
    }

    /** True when a previous copy of [pkgName] is kept, so [rollback] can restore it. */
    fun hasPrevious(pkgName: String): Boolean = named(pkgName, PREVIOUS_EXTENSION).isFile

    /**
     * Makes the previous copy of [pkgName] the installed one and keeps the copy that failed as `<package>.failed` for
     * diagnosis. False when there is no previous copy or a file operation failed. The previous copy is consumed, so a
     * second failure has nothing to roll back to.
     */
    fun rollback(pkgName: String): Boolean =
        synchronized(installLock) {
            val previous = named(pkgName, PREVIOUS_EXTENSION)
            val current = file(pkgName)

            try {
                val isRestorable = previous.isFile

                if (isRestorable) {
                    if (current.isFile) {
                        atomicMove(source = current, target = named(pkgName, FAILED_EXTENSION))
                    }

                    atomicMove(source = previous, target = current)
                }

                isRestorable
            } catch (_: IOException) {
                false
            }
        }

    /**
     * Copies [source] into the directory and keeps the copy only when [packages] reads it as a signed extension that
     * may replace the installed one. The checks run on the copy, so changing [source] meanwhile has no effect. Installs
     * run one at a time.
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

                // The version check and the move must be one step, or a slower older install replaces a newer one.
                synchronized(installLock) { replaceFromStaged(staged, packages) }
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

            // Android refuses an update that changes the number of signers, so this does too.
            candidate.signers.size != current.signers.size -> PrivateInstallRejection.SignerMismatch

            !candidate.signerHistory.containsAll(current.signerHistory) -> PrivateInstallRejection.SignerMismatch

            else -> null
        }

    private fun move(
        staged: File,
        candidate: ExtensionPackage,
        isReplacement: Boolean,
    ): PrivateInstallResult {
        val target = file(candidate.pkgName)

        if (isReplacement && target.isFile) {
            keepPrevious(candidate.pkgName, target)
        }

        atomicMove(source = staged, target = target)

        return PrivateInstallResult.Installed(candidate.pkgName, isReplacement)
    }

    // Copies first, so the installed file stays until the new one is moved over it. A crash in between leaves both.
    private fun keepPrevious(
        pkgName: String,
        current: File,
    ) {
        val copy = File.createTempFile("previous", ".$STAGING_EXTENSION", directory)

        try {
            current.copyTo(copy, overwrite = true)
            copy.setReadOnly()
            atomicMove(source = copy, target = named(pkgName, PREVIOUS_EXTENSION))
        } finally {
            copy.delete()
        }
    }

    private fun named(
        pkgName: String,
        extension: String,
    ): File {
        require(PACKAGE_NAME.matches(pkgName)) { "Invalid package name: $pkgName" }

        return File(directory, "$pkgName.$extension")
    }

    private companion object {
        const val FILE_EXTENSION = "ext"
        const val PREVIOUS_EXTENSION = "prev"
        const val FAILED_EXTENSION = "failed"
        const val STAGING_EXTENSION = "part"
        val PACKAGE_NAME = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+")
    }
}

private fun atomicMove(
    source: File,
    target: File,
) {
    Files.move(source.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
}
