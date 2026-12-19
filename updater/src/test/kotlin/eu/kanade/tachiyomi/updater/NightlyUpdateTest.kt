package eu.kanade.tachiyomi.updater

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NightlyUpdateTest {
    @Test
    fun `reads the commit from tachi and J2K file names`() {
        assertEquals("abc1234", NightlyUpdate.commitOf(listOf("SHA256SUMS", "tachi-nightly-20261215-abc1234-x86.apk")))
        assertEquals("def5678", NightlyUpdate.commitOf(listOf("tachiyomij2k-x86-nightly-20261023-def5678.apk")))
        assertNull(NightlyUpdate.commitOf(listOf("tachi-v1.3.0-x86.apk")))
    }

    @Test
    fun `the installed commit is never newer, at any length`() {
        assertFalse(
            NightlyUpdate
                .isNewer(
                    releaseCommit = "abc1234",
                    releasePublishedAt = "2026-12-15T12:31:18Z",
                    installedCommit = "abc1234ffff",
                    installedBuildTime = "2026-12-01T00:00Z",
                ),
        )
    }

    @Test
    fun `another commit is newer only when published after the installed build`() {
        assertTrue(
            NightlyUpdate
                .isNewer(
                    releaseCommit = "abc1234",
                    releasePublishedAt = "2026-12-15T12:31:18Z",
                    installedCommit = "0000000",
                    installedBuildTime = "2026-12-15T12:20Z",
                ),
        )
        assertFalse(
            NightlyUpdate
                .isNewer(
                    releaseCommit = "abc1234",
                    releasePublishedAt = "2026-12-15T12:31:18Z",
                    installedCommit = "0000000",
                    installedBuildTime = "2026-12-16T00:00Z",
                ),
        )
    }

    @Test
    fun `without a build time the commit decides`() {
        assertTrue(
            NightlyUpdate
                .isNewer(
                    releaseCommit = "abc1234",
                    releasePublishedAt = null,
                    installedCommit = "0000000",
                    installedBuildTime = "",
                ),
        )
        assertFalse(
            NightlyUpdate
                .isNewer(
                    releaseCommit = null,
                    releasePublishedAt = null,
                    installedCommit = "0000000",
                    installedBuildTime = "",
                ),
        )
    }

    @Test
    fun `lists the commits newest first and counts the rest`() {
        val compare = UpdaterJson.decodeFromString<GithubCompare>(UpdaterFixtures.fixture("compare.json"))

        assertEquals(
            listOf(
                "### Changes since your build (3)",
                "",
                "- fix(library): fix a thing (2222222)",
                "- feat(reader): add a thing (1111111)",
                "- … and 1 more",
                "",
            ).joinToString(separator = "\n"),
            NightlyUpdate.changesNotes(compare),
        )
        assertNull(NightlyUpdate.changesNotes(compare.copy(status = "behind")))
    }
}
