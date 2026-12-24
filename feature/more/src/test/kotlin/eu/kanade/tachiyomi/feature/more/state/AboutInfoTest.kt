package eu.kanade.tachiyomi.feature.more.state

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AboutInfoTest {
    @Test
    fun `a full commit is shown with seven characters`() {
        val info = AboutInfo(versionName = "0.1.0", buildType = "debug", commitSha = "e510dc5f1a2b3c4d5e6f")

        assertEquals("e510dc5", info.shortCommit)
    }

    @Test
    fun `a local build without a commit shows none`() {
        assertNull(AboutInfo(versionName = "0.1.0", buildType = "debug").shortCommit)
        assertNull(AboutInfo(versionName = "0.1.0", buildType = "debug", commitSha = "  ").shortCommit)
    }

    @Test
    fun `the version row copies the build, its full commit and build time`() {
        val info =
            AboutInfo(
                versionName = "1.8.0",
                buildType = "debug",
                buildTime = "Dec 18, 2026 10:00",
                commitSha = "e510dc5f1a2b3c4d",
            )

        assertEquals(
            listOf(
                "Version: 1.8.0 (debug)",
                "Commit: e510dc5f1a2b3c4d",
                "Build time: Dec 18, 2026 10:00",
            ).joinToString("\n"),
            info.clipboardText(),
        )
    }

    @Test
    fun `a local build without commit or build time copies its version only`() {
        val info = AboutInfo(versionName = "1.8.0", buildType = "debug", commitSha = "  ")

        assertEquals("Version: 1.8.0 (debug)", info.clipboardText())
    }

    @Test
    fun `the version row says each fact once`() {
        val nightly =
            AboutInfo(
                versionName = "nightly-20261224-e510dc5-nightly",
                buildType = "nightly",
                commitSha = "e510dc5f1a2b",
            )

        assertEquals("nightly-20261224-e510dc5", nightly.versionLabel)
        assertEquals(
            "0.1.0-debug · e510dc5",
            AboutInfo(versionName = "0.1.0-debug", buildType = "debug", commitSha = "e510dc5f1a2b").versionLabel,
        )
        assertEquals("1.0.0 (release)", AboutInfo(versionName = "1.0.0", buildType = "release").versionLabel)
    }
}
