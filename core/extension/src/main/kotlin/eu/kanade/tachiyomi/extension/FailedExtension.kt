package eu.kanade.tachiyomi.extension

/**
 * An installed extension whose load failed, so it has no sources. [libVersion] is null when its version name gives
 * none.
 */
data class FailedExtension(
    val name: String,
    val pkgName: String,
    val versionName: String,
    val versionCode: Long,
    val libVersion: Double?,
    val isNsfw: Boolean,
    val failure: LoadFailure,
)
