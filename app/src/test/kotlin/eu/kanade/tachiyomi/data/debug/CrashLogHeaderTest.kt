package eu.kanade.tachiyomi.data.debug

import eu.kanade.tachiyomi.extension.LoadedExtension
import eu.kanade.tachiyomi.feature.settings.state.DebugInfo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CrashLogHeaderTest {
    private val info =
        DebugInfo(
            versionName = "0.1.0",
            buildType = "release",
            commitSha = "f390456",
            buildTime = "Dec 18, 2026, 10:00",
            webView = "Android System WebView 131.0",
            abis = listOf("arm64-v8a"),
            model = "motorola moto g53 5G (cyprus64)",
            androidVersion = "14 (U1TDS34)",
        )

    @Test
    fun `the header names the build, the device and the extensions by name`() {
        val header =
            crashLogHeader(
                appId = "eu.kanade.tachiyomi",
                versionCode = 7L,
                info = info,
                extensions = listOf(extension(name = "MangaDex"), extension(name = "Comick")),
            )

        assertEquals(
            listOf(
                "App ID: eu.kanade.tachiyomi",
                "App version: 0.1.0 (release, f390456, 7, Dec 18, 2026, 10:00)",
                "Android version: 14 (U1TDS34)",
                "Device: motorola moto g53 5G (cyprus64)",
                "ABIs: arm64-v8a",
                "WebView: Android System WebView 131.0",
                "",
                "Installed extensions",
                "Comick (eu.kanade.tachiyomi.extension.comick) 1.4.5 [5, lib 1.4]",
                "MangaDex (eu.kanade.tachiyomi.extension.mangadex) 1.4.5 [5, lib 1.4]",
                "",
            ).joinToString("\n"),
            header,
        )
    }

    @Test
    fun `a local build without extensions says so`() {
        val header =
            crashLogHeader(
                appId = "eu.kanade.tachiyomi.debug",
                versionCode = 1L,
                info = info.copy(buildType = "debug", commitSha = "", buildTime = null, webView = null),
                extensions = emptyList(),
            )

        assertEquals(
            listOf(
                "App ID: eu.kanade.tachiyomi.debug",
                "App version: 0.1.0 (debug, local, 1, -)",
                "Android version: 14 (U1TDS34)",
                "Device: motorola moto g53 5G (cyprus64)",
                "ABIs: arm64-v8a",
                "WebView: none",
                "",
            ).joinToString("\n"),
            header,
        )
    }

    private fun extension(name: String) =
        LoadedExtension(
            name = name,
            pkgName = "eu.kanade.tachiyomi.extension.${name.lowercase()}",
            versionName = "1.4.5",
            versionCode = 5L,
            libVersion = 1.4,
            lang = "all",
            isNsfw = false,
            sources = emptyList(),
            factoryClass = null,
            isShared = false,
        )
}
