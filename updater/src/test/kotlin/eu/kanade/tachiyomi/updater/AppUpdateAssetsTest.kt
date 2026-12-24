package eu.kanade.tachiyomi.updater

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class AppUpdateAssetsTest {
    private val release = UpdaterFixtures.release("latest_release.json")

    @Test
    fun `picks the tachi file of the first ABI the release has`() {
        assertEquals("tachi-v1.3.0-arm64-v8a.apk", AppUpdateAssets.apkFor(release, listOf("arm64-v8a"))?.fileName)
        assertEquals(
            "tachi-v1.3.0-arm64-v8a.apk",
            AppUpdateAssets.apkFor(release, listOf("armeabi-v7a", "arm64-v8a"))?.fileName,
        )
    }

    @Test
    fun `tells x86 from x86_64`() {
        assertEquals("tachi-v1.3.0-x86.apk", AppUpdateAssets.apkFor(release, listOf("x86"))?.fileName)
        assertEquals("tachi-v1.3.0-x86_64.apk", AppUpdateAssets.apkFor(release, listOf("x86_64"))?.fileName)
    }

    @Test
    fun `finds the compile profile when the release has one`() {
        val profile = asset("tachi-v1.3.0.dm")

        assertNull(AppUpdateAssets.profileFor(release))
        assertEquals(profile, AppUpdateAssets.profileFor(release.copy(assets = release.assets + profile)))
    }

    @Test
    fun `falls back to the universal file`() {
        assertEquals("tachi-v1.3.0-universal.apk", AppUpdateAssets.apkFor(release, listOf("mips"))?.fileName)
        assertEquals("tachi-v1.3.0-universal.apk", AppUpdateAssets.apkFor(release, emptyList())?.fileName)
    }

    @Test
    fun `reads J2K's file names when the release has no tachi files`() {
        val j2k =
            release.copy(
                assets =
                    listOf(
                        asset("tachiyomij2k-universal-r9999.apk"),
                        asset("tachiyomij2k-arm64-v8a-r9999.apk"),
                    ),
            )

        assertEquals("tachiyomij2k-arm64-v8a-r9999.apk", AppUpdateAssets.apkFor(j2k, listOf("arm64-v8a"))?.fileName)
        assertEquals("tachiyomij2k-universal-r9999.apk", AppUpdateAssets.apkFor(j2k, listOf("x86"))?.fileName)
    }

    @Test
    fun `a release without an APK has nothing to install`() {
        val noApk = release.copy(assets = listOf(asset("SHA256SUMS")))

        assertNull(AppUpdateAssets.apkFor(noApk, listOf("arm64-v8a")))
    }

    @Test
    fun `finds the checksums file`() {
        assertEquals("SHA256SUMS", AppUpdateAssets.checksumsFor(release)?.fileName)
        assertNull(AppUpdateAssets.checksumsFor(release.copy(assets = emptyList())))
    }

    private fun asset(name: String) = GithubRelease.Asset(downloadLink = "https://example.invalid/$name", name = name)
}
