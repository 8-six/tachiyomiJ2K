package eu.kanade.tachiyomi.extension

import java.io.File

/** Reads extension APKs and installed extensions. The Android implementation is [AndroidExtensionPackages]. */
interface ExtensionPackages {
    /** The package in [file], or null when it is not a valid, signed APK of an extension. */
    fun archive(file: File): ExtensionPackage?

    /** The package to run for [pkgName]: the newer of the shared and the private one. */
    fun find(pkgName: String): ExtensionPackage?

    fun all(): List<ExtensionPackage>
}

/** The newer package wins and the shared one wins a tie, as in the J2K loader. */
internal fun selectExtensionPackage(
    shared: ExtensionPackage?,
    private: ExtensionPackage?,
): ExtensionPackage? =
    when {
        shared == null -> private
        private == null -> shared
        shared.versionCode >= private.versionCode -> shared
        else -> private
    }
