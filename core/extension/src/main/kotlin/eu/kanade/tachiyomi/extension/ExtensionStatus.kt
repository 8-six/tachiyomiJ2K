package eu.kanade.tachiyomi.extension

/** How an installed extension relates to what the repositories offer. */
data class ExtensionStatus(
    val hasUpdate: Boolean,
    val isObsolete: Boolean,
    val repoUrl: String?,
)

/** Keeps the highest [AvailableExtension.versionCode] of each package. A tie keeps the first entry. */
fun List<AvailableExtension>.newestPerPackage(): List<AvailableExtension> =
    groupBy { it.pkgName }.values.map { copies -> copies.maxBy { it.versionCode } }

fun AvailableExtension.isUpdateFor(
    installedVersionCode: Long,
    installedLibVersion: Double,
): Boolean = versionCode > installedVersionCode || libVersion > installedLibVersion

/**
 * Compares installed extensions with the repositories, keyed by package name. An empty [available] list means the
 * fetch failed or no repository is enabled, so it yields no statuses instead of marking every extension obsolete.
 */
fun statusesOf(
    installed: List<LoadedExtension>,
    available: List<AvailableExtension>,
): Map<String, ExtensionStatus> {
    if (available.isEmpty()) {
        return emptyMap()
    }

    val byPackage = available.newestPerPackage().associateBy { it.pkgName }

    return installed.associate { extension ->
        val offered = byPackage[extension.pkgName]

        extension.pkgName to
            ExtensionStatus(
                hasUpdate = offered?.isUpdateFor(extension.versionCode, extension.libVersion) == true,
                isObsolete = offered == null,
                repoUrl = offered?.repoUrl,
            )
    }
}

/** Source id to the stub that a repository lists, for sources whose extension is not installed. */
fun List<AvailableExtension>.sourceStubs(): Map<Long, AvailableSource> =
    newestPerPackage().flatMap { it.sources }.associateBy { it.id }

/** The ids of the sources of installed extensions that no repository offers any more, J2K's orphaned sources. */
fun obsoleteSourceIds(
    installed: List<LoadedExtension>,
    statuses: Map<String, ExtensionStatus>,
): Set<Long> =
    installed
        .filter { extension -> statuses[extension.pkgName]?.isObsolete == true }
        .flatMapTo(mutableSetOf()) { extension -> extension.sources.map { source -> source.id } }
