package eu.kanade.tachiyomi.extension

import android.annotation.SuppressLint
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.graphics.drawable.Drawable
import android.os.Build
import java.io.File

@Suppress("TooManyFunctions") // Each package read has an old and a new form of the platform's call.
class AndroidExtensionPackages(
    private val packageManager: PackageManager,
    private val privateStore: PrivateExtensionStore,
) : ExtensionPackages {
    override fun archive(file: File): ExtensionPackage? {
        val path = file.absolutePath
        val info = packageManager.getPackageArchiveInfo(path, PACKAGE_FLAGS) ?: return null

        info.applicationInfo?.fixBasePaths(path)

        return read(info, isShared = false)
    }

    override fun find(pkgName: String): ExtensionPackage? {
        val privateFile = privateStore.file(pkgName)
        val privatePackage =
            if (privateFile.isFile) {
                privateFile.setReadOnly()
                archive(privateFile)
            } else {
                null
            }

        return selectExtensionPackage(shared = shared(pkgName), private = privatePackage)
    }

    /** The icon in the APK that runs for [pkgName], or null when the package is gone. */
    fun icon(pkgName: String): Drawable? {
        val extension = find(pkgName) ?: return null
        val info =
            if (extension.isShared) {
                packageInfo(pkgName).applicationInfo
            } else {
                packageManager.getPackageArchiveInfo(extension.sourceDir, 0)?.applicationInfo?.apply {
                    fixBasePaths(extension.sourceDir)
                }
            }

        return info?.loadUnbadgedIcon(packageManager)
    }

    override fun all(): List<ExtensionPackage> {
        val shared = installedPackages().mapNotNull { info -> read(info, isShared = true) }
        val private =
            privateStore.files().mapNotNull { file ->
                file.setReadOnly()
                archive(file)
            }

        val names = (shared + private).map { it.pkgName }.distinct()

        return names.mapNotNull { pkgName ->
            selectExtensionPackage(
                shared = shared.find { it.pkgName == pkgName },
                private = private.find { it.pkgName == pkgName },
            )
        }
    }

    fun isInstalledBy(
        pkgName: String,
        installerPackage: String,
    ): Boolean =
        try {
            installerOf(pkgName) == installerPackage
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }

    private fun installerOf(pkgName: String): String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            packageManager.getInstallSourceInfo(pkgName).installingPackageName
        } else {
            @Suppress("DEPRECATION") // The replacement needs API 30.
            packageManager.getInstallerPackageName(pkgName)
        }

    private fun shared(pkgName: String): ExtensionPackage? =
        try {
            read(packageInfo(pkgName), isShared = true)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }

    private fun packageInfo(pkgName: String): PackageInfo =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(PACKAGE_FLAGS.toLong()))
        } else {
            @Suppress("DEPRECATION") // The replacement needs API 33.
            packageManager.getPackageInfo(pkgName, PACKAGE_FLAGS)
        }

    // Extensions are found by the feature they declare, which needs the app to hold QUERY_ALL_PACKAGES (as J2K does).
    @SuppressLint("QueryPermissionsNeeded")
    private fun installedPackages(): List<PackageInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getInstalledPackages(PackageManager.PackageInfoFlags.of(PACKAGE_FLAGS.toLong()))
        } else {
            @Suppress("DEPRECATION") // The replacement needs API 33.
            packageManager.getInstalledPackages(PACKAGE_FLAGS)
        }

    // Internal for the signer tests: Robolectric cannot verify APK signatures.
    internal fun read(
        info: PackageInfo,
        isShared: Boolean,
    ): ExtensionPackage? {
        val appInfo = info.applicationInfo

        return if (appInfo == null || info.reqFeatures.orEmpty().none { it.name == EXTENSION_FEATURE }) {
            null
        } else {
            val signing = info.signingInfo
            val history = signing?.signingCertificateHistory.orEmpty().digests()
            val contents = signing?.apkContentsSigners.orEmpty().digests()
            val isMultiSigner = signing?.hasMultipleSigners() == true

            ExtensionPackage(
                pkgName = info.packageName,
                name = packageManager.getApplicationLabel(appInfo).toString().substringAfter(LABEL_PREFIX),
                versionName = info.versionName,
                versionCode = info.longVersionCode,
                sourceDir = appInfo.sourceDir.orEmpty(),
                signers = if (isMultiSigner) contents else history.takeLast(1).ifEmpty { contents },
                signerHistory = if (isMultiSigner) contents else history.ifEmpty { contents },
                metadata = ExtensionMetadata.from(appInfo.metaData),
                isShared = isShared,
            )
        }
    }

    private fun Array<out Signature>.digests(): List<String> = map { ExtensionSignatures.sha256(it.toByteArray()) }

    // getPackageArchiveInfo leaves sourceDir null on Android 13 and later, which breaks loading assets and the icon.
    private fun ApplicationInfo.fixBasePaths(apkPath: String) {
        if (sourceDir == null) sourceDir = apkPath
        if (publicSourceDir == null) publicSourceDir = apkPath
    }

    companion object {
        const val EXTENSION_FEATURE = "tachiyomi.extension"

        private const val LABEL_PREFIX = "Tachiyomi: "

        // GET_SIGNATURES as in J2K: older Android versions read the signers of an APK file only when it is set, and an
        // APK without signers is rejected as not signed.
        @Suppress("DEPRECATION")
        private const val PACKAGE_FLAGS =
            PackageManager.GET_CONFIGURATIONS or
                PackageManager.GET_META_DATA or
                PackageManager.GET_SIGNATURES or
                PackageManager.GET_SIGNING_CERTIFICATES
    }
}
