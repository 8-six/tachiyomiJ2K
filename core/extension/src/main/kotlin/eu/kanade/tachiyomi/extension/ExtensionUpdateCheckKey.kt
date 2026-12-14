package eu.kanade.tachiyomi.extension

/** One offered update. A new [versionCode] of the same package is a new update and may notify again. */
data class ExtensionUpdateCheckKey(
    val pkgName: String,
    val versionCode: Long,
)
