package eu.kanade.tachiyomi.updater

/** Picks the file of a release that fits a device, as J2K's `GithubRelease.downloadLinkFor`. */
object AppUpdateAssets {
    const val CHECKSUMS = "SHA256SUMS"

    private const val UNIVERSAL = "universal"
    private const val TACHI_PREFIX = "tachi-"
    private const val J2K_PREFIX = "tachiyomij2k-"

    /**
     * The APK for the first of [abis] that the release has a file for, else its universal APK. Tachi's
     * `tachi-<label>-<abi>.apk` files win over J2K's `tachiyomij2k-<abi>-<label>.apk` when a release has both. Null
     * when the release has no APK.
     */
    fun apkFor(
        release: GithubRelease,
        abis: List<String>,
    ): GithubRelease.Asset? {
        val apks = release.assets.filter { asset -> asset.fileName.endsWith(".apk") }
        val tachi = apks.filter { asset -> asset.fileName.startsWith(TACHI_PREFIX) }
        val j2k = apks.filter { asset -> asset.fileName.startsWith(J2K_PREFIX) }
        val wanted = abis + UNIVERSAL

        return wanted.firstNotNullOfOrNull { abi -> tachi.find { it.fileName.endsWith("-$abi.apk") } }
            ?: wanted.firstNotNullOfOrNull { abi -> j2k.find { it.fileName.startsWith("$J2K_PREFIX$abi-") } }
            ?: apks.firstOrNull()
    }

    /** The compile profile of the release's APKs, `tachi-<label>.dm`, if it has one: the same for every ABI. */
    fun profileFor(release: GithubRelease): GithubRelease.Asset? =
        release.assets.find { asset -> asset.fileName.startsWith(TACHI_PREFIX) && asset.fileName.endsWith(".dm") }

    /** The release's `SHA256SUMS`, if it has one. */
    fun checksumsFor(release: GithubRelease): GithubRelease.Asset? =
        release.assets.find { asset -> asset.fileName == CHECKSUMS }
}
