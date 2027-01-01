package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.CoverCandidate
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class CoverChooserTest {
    private val measured = mutableListOf<String>()

    private suspend fun choose(
        vararg candidates: CoverCandidate,
        sizes: Map<String, Pair<Int, Int>> = emptyMap(),
    ): CoverCandidate? =
        rank(*candidates, sizes = sizes).firstOrNull()

    private suspend fun rank(
        vararg candidates: CoverCandidate,
        sizes: Map<String, Pair<Int, Int>> = emptyMap(),
    ): List<CoverCandidate> =
        CoverChooser.rank(candidates.toList()) { url ->
            measured += url
            sizes[url]
        }

    @Test
    fun `the cover with the most pixels wins`() =
        runTest {
            val best =
                choose(
                    CoverCandidate(url = "mangabaka", width = 690, height = 1000, source = 11),
                    CoverCandidate(url = "comick", width = 960, height = 1246, source = 12),
                    CoverCandidate(url = "anilist", width = 460, height = 650, source = 2),
                )

            assertEquals("comick", best?.url)
            assertEquals(emptyList<String>(), measured)
        }

    @Test
    fun `covers offered without a size are measured`() =
        runTest {
            val best =
                choose(
                    CoverCandidate(url = "known", width = 690, height = 1000),
                    CoverCandidate(url = "unknown-big"),
                    CoverCandidate(url = "unknown-small"),
                    sizes = mapOf("unknown-big" to (1200 to 1800), "unknown-small" to (200 to 300)),
                )

            assertEquals("unknown-big", best?.url)
            assertEquals(listOf("unknown-big", "unknown-small"), measured)
            assertEquals(1200, best?.width)
            assertEquals(1800, best?.height)
        }

    @Test
    fun `a size that can't be told is the same as not knowing`() =
        runTest {
            // The first tracker stays when nothing is known about any of them.
            assertEquals("a", choose(CoverCandidate(url = "a"), CoverCandidate(url = "b"))?.url)
            // But a cover that is known to be big beats one that can't be measured.
            assertEquals(
                "b",
                choose(CoverCandidate(url = "a"), CoverCandidate(url = "b", width = 100, height = 150))?.url,
            )
        }

    @Test
    fun `of covers of the same size the first tracker wins`() =
        runTest {
            val best =
                choose(
                    CoverCandidate(url = "first", width = 600, height = 900),
                    CoverCandidate(url = "second", width = 600, height = 900),
                )

            assertEquals("first", best?.url)
        }

    @Test
    fun `a banner doesn't beat a cover`() =
        runTest {
            val best =
                choose(
                    CoverCandidate(url = "cover", width = 400, height = 600),
                    CoverCandidate(url = "banner", width = 1900, height = 400),
                )

            assertEquals("cover", best?.url)
            // Unless it is all there is.
            assertEquals("banner", choose(CoverCandidate(url = "banner", width = 1900, height = 400))?.url)
        }

    @Test
    fun `the newest sharp cover beats a bigger old one`() =
        runTest {
            val best =
                choose(
                    CoverCandidate(url = "first volume", width = 1400, height = 2000, index = "1"),
                    CoverCandidate(url = "no number", width = 2000, height = 3000),
                    CoverCandidate(url = "newest", width = 690, height = 1000, index = "12"),
                    CoverCandidate(url = "older", width = 960, height = 1400, index = "11.5"),
                )

            assertEquals("newest", best?.url)
        }

    @Test
    fun `a newer cover that is a thumbnail loses to a sharp old one`() =
        runTest {
            val best =
                choose(
                    CoverCandidate(url = "newest", index = "12"),
                    CoverCandidate(url = "sharp", width = 700, height = 1000, index = "3"),
                    sizes = mapOf("newest" to (225 to 320)),
                )

            assertEquals("sharp", best?.url)
        }

    @Test
    fun `one cover isn't measured and no cover is none`() =
        runTest {
            assertEquals("only", choose(CoverCandidate(url = "only"))?.url)
            assertEquals(emptyList<String>(), measured)
            assertNull(choose())
        }

    @Test
    fun `the covers come from the best to the worst, without those that don't show the front`() =
        runTest {
            val ranked =
                rank(
                    CoverCandidate(url = "old", width = 690, height = 1000, type = "volume", index = "1"),
                    CoverCandidate(url = "poster", width = 2000, height = 3000, type = "other", index = "9"),
                    CoverCandidate(url = "new", width = 690, height = 1000, type = "volume", index = "8"),
                    CoverCandidate(url = "back", width = 690, height = 1000, type = "volume", note = "Back cover"),
                )

            assertEquals(listOf("new", "old"), ranked.map { it.url })
        }

    @Test
    fun `a cover that doesn't show the front is better than none`() =
        runTest {
            assertEquals("poster", choose(CoverCandidate(url = "poster", type = "other"))?.url)
        }
}
