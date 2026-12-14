package eu.kanade.tachiyomi.extension

/** Receives the package changes that [PackageChangeHandler] accepts. Each call is for one package name. */
interface PackageChangeListener {
    suspend fun onPackageAdded(pkgName: String)

    suspend fun onPackageReplaced(pkgName: String)

    suspend fun onPackageRemoved(pkgName: String)
}
