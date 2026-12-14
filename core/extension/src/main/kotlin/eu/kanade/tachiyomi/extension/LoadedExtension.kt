package eu.kanade.tachiyomi.extension

import eu.kanade.tachiyomi.source.Source

data class LoadedExtension(
    val name: String,
    val pkgName: String,
    val versionName: String,
    val versionCode: Long,
    val libVersion: Double,
    val lang: String,
    val isNsfw: Boolean,
    val sources: List<Source>,
    val factoryClass: String?,
    val isShared: Boolean,
)
