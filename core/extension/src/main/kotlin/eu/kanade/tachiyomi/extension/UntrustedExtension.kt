package eu.kanade.tachiyomi.extension

data class UntrustedExtension(
    val name: String,
    val pkgName: String,
    val versionName: String,
    val versionCode: Long,
    val libVersion: Double,
    val signers: List<String>,
)
