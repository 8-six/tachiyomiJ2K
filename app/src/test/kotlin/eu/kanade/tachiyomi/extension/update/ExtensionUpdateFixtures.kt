package eu.kanade.tachiyomi.extension.update

import eu.kanade.tachiyomi.extension.AvailableExtension
import eu.kanade.tachiyomi.extension.LoadedExtension

fun installedExtension(
    pkg: String,
    versionCode: Long = 5,
) = LoadedExtension(
    name = pkg,
    pkgName = pkg,
    versionName = "1",
    versionCode = versionCode,
    libVersion = 1.5,
    lang = "en",
    isNsfw = false,
    sources = emptyList(),
    factoryClass = null,
    isShared = true,
)

fun availableExtension(
    pkg: String,
    versionCode: Long = 6,
) = AvailableExtension(
    name = pkg,
    pkgName = pkg,
    versionName = "1",
    versionCode = versionCode,
    libVersion = 1.5,
    lang = "en",
    isNsfw = false,
    apkName = "x.apk",
    iconUrl = "x.png",
    sources = emptyList(),
    repoUrl = "https://a.example",
)
