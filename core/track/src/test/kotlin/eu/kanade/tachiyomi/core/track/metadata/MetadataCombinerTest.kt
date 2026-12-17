package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.CoverCandidate
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.Field
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class MetadataCombinerTest {
    private val all = Field.entries.toSet()

    // What each tracker says. A tracker is a number.
    private val says =
        mutableMapOf(
            1 to
                TrackWorkMetadata(
                    title = "One",
                    authors = "A1",
                    tags = listOf("t1"),
                    covers = listOf(CoverCandidate(url = "c1", width = 690, height = 1000, source = 1)),
                    coverUrl = "c1",
                ),
            2 to
                TrackWorkMetadata(
                    title = "Two",
                    artists = "R2",
                    description = "D2",
                    covers = listOf(CoverCandidate(url = "c2", width = 960, height = 1246, source = 2)),
                    coverUrl = "c2",
                ),
            3 to TrackWorkMetadata(title = "Three", status = WorkPublishingStatus.ONGOING),
        )

    private val asked = mutableListOf<Int>()

    @Suppress("LongParameterList") // Mirrors combine's settings, each with the default most tests use.
    private suspend fun combine(
        vararg sources: Pair<Int, Set<Field>>,
        wanted: Set<Field> = all,
        isFillingGaps: Boolean = true,
        isWantingAllCovers: Boolean = false,
        failing: Set<Int> = emptySet(),
        cancelling: Set<Int> = emptySet(),
    ): MetadataCombiner.Result {
        asked.clear()

        return MetadataCombiner.combine(
            sources = sources.map { MetadataCombiner.Source(tracker = it.first, fields = it.second) },
            wanted = wanted,
            fillGaps = isFillingGaps,
            wantAllCovers = isWantingAllCovers,
            idOf = { it },
            fetch = { id ->
                asked += id

                if (id in failing) throw IOException("down $id")
                if (id in cancelling) throw CancellationException("cancelled at $id")

                // Like a real tracker, only what it may give.
                says.getValue(id).filter(sources.first { it.first == id }.second)
            },
        )
    }

    private fun coverUrls(metadata: TrackWorkMetadata?): List<String>? =
        metadata?.run { coverCandidates().map { it.url } }

    private fun completeFirst() {
        says[1] = says.getValue(1).copy(artists = "r", description = "d", status = WorkPublishingStatus.ONGOING)
    }

    @Test
    fun `a tracker that has everything is the only one asked`() =
        runTest {
            says[1] =
                TrackWorkMetadata(
                    title = "t",
                    authors = "a",
                    artists = "r",
                    description = "d",
                    coverUrl = "c",
                    tags = listOf("x"),
                    status = WorkPublishingStatus.ONGOING,
                )

            val result = combine(1 to all, 2 to all)

            assertEquals(listOf(1), asked)
            assertEquals("t", result.metadata?.title)
        }

    @Test
    fun `what a tracker lacks is taken from the next`() =
        runTest {
            val metadata = combine(1 to all, 2 to all).metadata

            assertEquals(listOf(1, 2), asked)
            // The first has the title and authors, the second adds what is missing.
            assertEquals("One", metadata?.title)
            assertEquals("A1", metadata?.authors)
            assertEquals("R2", metadata?.artists)
            assertEquals("D2", metadata?.description)
        }

    @Test
    fun `without filling gaps only the first is asked`() =
        runTest {
            val metadata = combine(1 to all, 2 to all, isFillingGaps = false).metadata

            assertEquals(listOf(1), asked)
            assertNull(metadata?.artists)
        }

    @Test
    fun `a tracker that can't add anything isn't asked`() =
        runTest {
            // Tracker 2 may only give the cover, and the wanted details are all there once the cover is.
            completeFirst()
            combine(1 to all, 2 to setOf(Field.COVER))

            assertEquals(listOf(1), asked)

            // Not even the first one when it has nothing to give.
            combine(1 to emptySet(), 2 to all)

            assertEquals(listOf(2), asked)
        }

    @Test
    fun `details that aren't wanted don't make a tracker useful`() =
        runTest {
            combine(1 to all, 2 to setOf(Field.ARTISTS), wanted = setOf(Field.TITLE))

            assertEquals(listOf(1), asked)
        }

    @Test
    fun `all trackers with a cover are asked when covers are compared`() =
        runTest {
            completeFirst()

            val metadata = combine(1 to all, 2 to all, 3 to setOf(Field.TITLE), isWantingAllCovers = true).metadata

            // 3 has no cover to offer and nothing missing to give.
            assertEquals(listOf(1, 2), asked)
            assertEquals(listOf("c1", "c2"), coverUrls(metadata))
        }

    @Test
    fun `covers are compared even without filling gaps`() =
        runTest {
            val metadata = combine(1 to all, 2 to all, isFillingGaps = false, isWantingAllCovers = true).metadata

            assertEquals(listOf(1, 2), asked)
            assertEquals(listOf("c1", "c2"), coverUrls(metadata))
        }

    @Test
    fun `a tracker can be the source of only the cover`() =
        runTest {
            completeFirst()

            val metadata =
                combine(1 to all - Field.COVER, 2 to setOf(Field.COVER), isWantingAllCovers = true).metadata

            assertEquals("One", metadata?.title)
            assertEquals(listOf("c2"), coverUrls(metadata))
        }

    @Test
    fun `a tracker that fails doesn't stop the others and is reported`() =
        runTest {
            val result = combine(1 to all, 2 to all, failing = setOf(1))

            assertEquals(listOf(1, 2), asked)
            assertEquals("Two", result.metadata?.title)
            assertEquals(listOf(1 to "down 1"), result.failures)
        }

    @Test
    fun `when every tracker fails there is nothing`() =
        runTest {
            val result = combine(1 to all, 2 to all, failing = setOf(1, 2))

            assertNull(result.metadata)
            assertEquals(listOf(1, 2), result.failures.map { it.first })
        }

    @Test
    fun `a cancellation is never swallowed`() {
        val error =
            assertThrows<CancellationException> {
                runBlocking { combine(1 to all, 2 to all, cancelling = setOf(1)) }
            }

        assertEquals("cancelled at 1", error.message)
        // The next tracker isn't asked either.
        assertEquals(listOf(1), asked)
    }

    @Test
    fun `without any source there is nothing`() =
        runTest {
            val result = combine()

            assertNull(result.metadata)
            assertTrue(asked.isEmpty())
            assertTrue(result.failures.isEmpty())
        }

    @Test
    fun `the order of the trackers decides which one provides a detail`() =
        runTest {
            assertEquals("Two", combine(2 to all, 1 to all).metadata?.title)
            assertEquals("One", combine(1 to all, 2 to all).metadata?.title)
        }
}
