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
}
