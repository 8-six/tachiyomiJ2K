package eu.kanade.tachiyomi.extension

import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** Packages the test installs and removes by hand. Reads come from the manager's dispatcher. */
class FakeExtensionPackages : ExtensionPackages {
    private val installed = ConcurrentHashMap<String, ExtensionPackage>()

    fun install(extension: ExtensionPackage) {
        installed[extension.pkgName] = extension
    }

    fun uninstall(pkgName: String) {
        installed.remove(pkgName)
    }

    override fun archive(file: File): ExtensionPackage? = null

    override fun find(pkgName: String): ExtensionPackage? = installed[pkgName]

    override fun all(): List<ExtensionPackage> = installed.values.toList()
}
