package eu.kanade.tachiyomi.extension

/** An extension that a repository offers. [repoUrl] is the index URL that served it. */
data class AvailableExtension(
    val name: String,
    val pkgName: String,
    val versionName: String,
    val versionCode: Long,
    val libVersion: Double,
    val lang: String,
    val isNsfw: Boolean,
    val apkName: String,
    val iconUrl: String,
    val sources: List<AvailableSource>,
    val repoUrl: String,
) {
    /** The APK location: an absolute [apkName] is used as is, a bare file name is looked up under [repoUrl]. */
    val apkUrl: String
        get() = if (apkName.startsWith("http")) apkName else "$repoUrl/apk/$apkName"
}
