package eu.kanade.tachiyomi.updater

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AppVersionTest {
    @Test
    fun `a higher version is newer, whatever the prefix`() {
        assertTrue(AppVersion.isNewer(versionTag = "v1.3.0", currentVersion = "1.2.9"))
        assertTrue(AppVersion.isNewer(versionTag = "r1.10.0", currentVersion = "v1.9.5"))
        assertFalse(AppVersion.isNewer(versionTag = "v1.2.0", currentVersion = "1.3.0"))
        assertFalse(AppVersion.isNewer(versionTag = "v1.3.0", currentVersion = "1.3.0"))
    }

    @Test
    fun `an extra patch number is newer`() {
        assertTrue(AppVersion.isNewer(versionTag = "v1.2.3.1", currentVersion = "1.2.3"))
        assertFalse(AppVersion.isNewer(versionTag = "v1.2.3", currentVersion = "1.2.3.1"))
    }

    @Test
    fun `a stable build doesn't move to a beta of its version but a beta moves on`() {
        assertFalse(AppVersion.isNewer(versionTag = "v1.2.3-b1", currentVersion = "1.2.3"))
        assertTrue(AppVersion.isNewer(versionTag = "v1.2.3", currentVersion = "1.2.3-b1"))
        assertTrue(AppVersion.isNewer(versionTag = "v1.2.3-b2", currentVersion = "1.2.3-b1"))
        assertFalse(AppVersion.isNewer(versionTag = "v1.2.3-b1", currentVersion = "1.2.3-b2"))
    }

    @Test
    fun `a tag that isn't a version is never newer`() {
        assertFalse(AppVersion.isNewer(versionTag = "nightly", currentVersion = "1.2.3"))
        assertFalse(AppVersion.isNewer(versionTag = "v2.0.0", currentVersion = "nightly-20261215-abc1234"))
    }
}
