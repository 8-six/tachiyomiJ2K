package eu.kanade.tachiyomi.extension

import java.io.File

/**
 * Installs with the installer that [mode] names when the install starts, so a change in the settings applies to the
 * next install. As in J2K, the package installer mode updates an extension that has a private copy privately, so the
 * update replaces that copy instead of adding a shared one beside it.
 */
class PreferredExtensionInstaller(
    private val mode: () -> ExtensionInstallerMode,
    private val system: ExtensionInstaller,
    private val shizuku: ExtensionInstaller,
    private val private: ExtensionInstaller,
    private val isPrivatelyInstalled: suspend (pkgName: String) -> Boolean,
) : ExtensionInstaller {
    override suspend fun install(
        apk: File,
        extension: ExtensionPackage,
    ): InstallFailure? {
        val installer =
            when (mode()) {
                ExtensionInstallerMode.SHIZUKU -> {
                    shizuku
                }

                ExtensionInstallerMode.PRIVATE -> {
                    private
                }

                ExtensionInstallerMode.PACKAGE_INSTALLER -> {
                    if (isPrivatelyInstalled(extension.pkgName)) private else system
                }
            }

        return installer.install(apk, extension)
    }
}
