package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.data.WorkCustomCover
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.CoverCandidate
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.Field
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okio.Buffer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class TrackMetadataSyncTest {
    private val server = MockWebServer()

    @BeforeEach
    fun startServer() {
        server.start()
    }

    @AfterEach
    fun stopServer() {
        server.close()
    }

    @Test
    fun `trackers are asked in the settings' order, the work's preferred tracker first`() =
        runTest {
            withMetadataFixture(this) {
                link(aniList, comicK, mangaBaka)
                settings = settings.copy(isUsingAnonymousTrackers = false)

                assertEquals(
                    listOf(TrackerIds.MANGABAKA, TrackerIds.COMICK, TrackerIds.ANILIST),
                    sync.sources(key).map { (_, service) -> service.id },
                )

                settings = settings.copy(trackers = TrackMetadataOrders.trackers(value = "2,11,12"))

                assertEquals(
                    listOf(TrackerIds.ANILIST, TrackerIds.MANGABAKA, TrackerIds.COMICK),
                    sync.sources(key).map { (_, service) -> service.id },
                )

                prefer(comicK)

                assertEquals(
                    listOf(TrackerIds.COMICK, TrackerIds.ANILIST, TrackerIds.MANGABAKA),
                    sync.sources(key).map { (_, service) -> service.id },
                )
            }
        }

    @Test
    fun `the first tracker that has a detail provides it and a tracker turned off isn't asked`() =
        runTest {
            withMetadataFixture(this) {
                link(aniList, mangaBaka)
                mangaBaka.details = TrackWorkMetadata(title = "Blue Period (Baka)", artists = null)
                aniList.details = TrackWorkMetadata(title = "Blue Period (AniList)", artists = "Yamaguchi")

                val result = sync.sync(key = key, overwrite = false)

                assertEquals(MetadataSyncResult.Synced(setOf(Field.TITLE, Field.ARTISTS)), result)
                assertEquals("Blue Period (Baka)", edits()?.title)
                assertEquals("Yamaguchi", edits()?.artist)

                settings = settings.copy(trackers = TrackMetadataOrders.trackers(value = "!11,2"))
                aniList.asked.clear()
                mangaBaka.asked.clear()

                sync.sync(key = key, overwrite = true)

                assertTrue(mangaBaka.asked.isEmpty())
                assertEquals("Blue Period (AniList)", edits()?.title)
            }
        }

    @Test
    fun `a lookup offers what each tracker says and saves nothing`() =
        runTest {
            withMetadataFixture(this) {
                link(aniList, mangaBaka)
                settings = settings.copy(isUsingAnonymousTrackers = false, fields = setOf(Field.TITLE))
                mangaBaka.details = TrackWorkMetadata(title = "Baka", coverUrl = "https://example.org/baka.jpg")
                aniList.details = TrackWorkMetadata(title = "AniList", artists = "Yamaguchi")

                val found = sync.lookup(key)

                assertEquals("Baka", found.metadata?.title)
                assertEquals("Yamaguchi", found.metadata?.artists)
                assertEquals(listOf(TrackerIds.MANGABAKA, TrackerIds.ANILIST), found.offers.map { it.first })
                assertEquals(listOf("https://example.org/baka.jpg"), found.covers.map { it.url })
                assertEquals(emptyList<String>(), found.failures)
                assertNull(edits())
            }
        }

    @Test
    fun `a tracker that breaks is named by a lookup and the others still answer`() =
        runTest {
            withMetadataFixture(this) {
                link(aniList, mangaBaka)
                settings = settings.copy(isUsingAnonymousTrackers = false)
                mangaBaka.failure = IllegalStateException("broken answer")
                aniList.details = TrackWorkMetadata(title = "AniList")

                val found = sync.lookup(key)

                assertEquals("AniList", found.metadata?.title)
                assertEquals(listOf(mangaBaka.name), found.failures)
            }
        }

    @Test
    fun `an anonymous search that breaks leaves the others to answer and is tried again`() =
        runTest {
            withMetadataFixture(this) {
                link(aniList)
                settings = settings.copy(isSyncingOnRefresh = true, fields = setOf(Field.TITLE))
                aniList.details = TrackWorkMetadata(title = "AniList")
                comicK.failure = IllegalStateException("unexpected reply")
                // One sync keeps the matches it found, as the app's does.
                val kept = sync

                assertEquals(MetadataSyncResult.Synced(setOf(Field.TITLE)), kept.syncOnRefresh(key))
                assertTrue(comicK.searches.isEmpty())

                comicK.failure = null
                kept.syncOnRefresh(key)

                assertEquals(1, comicK.searches.size)
            }
        }

    @Test
    fun `without filling gaps only the first tracker is asked, unless covers are compared`() =
        runTest {
            withMetadataFixture(this) {
                link(aniList, mangaBaka)
                settings = settings.copy(isFillingGaps = false, isPickingBestCover = false)
                mangaBaka.details = TrackWorkMetadata(title = "Baka")
                aniList.details = TrackWorkMetadata(artists = "Yamaguchi")

                sync.sync(key = key, overwrite = false)

                assertTrue(aniList.asked.isEmpty())
                assertNull(edits()?.artist)
            }
        }

    @Test
    fun `only the details to sync are taken, and per tracker only what it may provide`() =
        runTest {
            withMetadataFixture(this) {
                link(aniList, mangaBaka)
                settings =
                    settings.copy(
                        fields = setOf(Field.TITLE, Field.DESCRIPTION),
                        trackerFields = mapOf(TrackerIds.MANGABAKA to setOf(Field.TITLE)),
                    )
                mangaBaka.details = TrackWorkMetadata(title = "Baka", description = "Baka's", authors = "Someone")
                aniList.details = TrackWorkMetadata(description = "AniList's")

                val result = sync.sync(key = key, overwrite = false)

                assertEquals(MetadataSyncResult.Synced(setOf(Field.TITLE, Field.DESCRIPTION)), result)
                assertEquals("Baka", edits()?.title)
                assertEquals("AniList's", edits()?.description)
                assertNull(edits()?.author)
            }
        }

    @Test
    fun `edits are kept on an automatic sync and replaced when overwriting`() =
        runTest {
            withMetadataFixture(this) {
                link(mangaBaka)
                custom.edit(key = key, info = WorkCustomInfo(author = "Edited"))
                mangaBaka.details = TrackWorkMetadata(authors = "Yamaguchi Tsubasa", status = 2)
                settings = settings.copy(isSyncingOnRefresh = true)

                assertEquals(MetadataSyncResult.Synced(setOf(Field.STATUS)), sync.syncOnRefresh(key))
                assertEquals("Edited", edits()?.author)

                settings = settings.copy(isOverwritingEdits = true)

                assertEquals(MetadataSyncResult.Synced(setOf(Field.AUTHORS)), sync.syncOnRefresh(key))
                assertEquals("Yamaguchi Tsubasa", edits()?.author)
            }
        }

    @Test
    fun `a detail equal to the source's isn't a change`() =
        runTest {
            withMetadataFixture(this) {
                link(mangaBaka)
                mangaBaka.details = TrackWorkMetadata(authors = "Mori", description = "From the source", status = 1)

                assertEquals(MetadataSyncResult.Synced(emptySet()), sync.sync(key = key, overwrite = true))
                assertNull(edits())
            }
        }

    @Test
    fun `tags are added or replaced as set, with the series type tag`() =
        runTest {
            withMetadataFixture(this) {
                link(mangaBaka)
                mangaBaka.details =
                    TrackWorkMetadata(tags = listOf("Art"), seriesType = TrackWorkMetadata.SeriesType.MANGA)
                settings = settings.copy(tagsMode = MetadataApply.TAGS_ADD)

                sync.sync(key = key, overwrite = false)

                assertEquals(listOf("Drama", "Art", "Manga"), edits()?.genres)

                settings = settings.copy(tagsMode = MetadataApply.TAGS_REPLACE, isAddingSeriesTypeTag = false)
                sync.sync(key = key, overwrite = true)

                assertEquals(listOf("Art"), edits()?.genres)
            }
        }

    @Test
    fun `alternative titles go under the description when wanted`() =
        runTest {
            withMetadataFixture(this) {
                link(mangaBaka)
                mangaBaka.details = TrackWorkMetadata(description = "About", alternativeTitles = listOf("Burū Piriodo"))
                settings = settings.copy(isAppendingAlternativeTitles = true)

                sync.sync(key = key, overwrite = false)

                assertEquals("About\n\nAlternative titles: Burū Piriodo", edits()?.description)
            }
        }

    @Test
    fun `the cover is loaded for a work in the library`() =
        runTest {
            withMetadataFixture(this) {
                link(mangaBaka)
                server.enqueue(cover())
                mangaBaka.details = TrackWorkMetadata(coverUrl = server.url("/cover.png").toString())

                val result = sync.sync(key = key, overwrite = false)

                assertEquals(MetadataSyncResult.Synced(setOf(Field.COVER)), result)
                assertTrue(COVER.contentEquals(custom.cover(key)))
            }
        }

    @Test
    fun `a work outside the library keeps its cover`() =
        runTest {
            withMetadataFixture(this, isFavorite = false) {
                link(mangaBaka)
                mangaBaka.details = TrackWorkMetadata(coverUrl = server.url("/cover.png").toString())

                assertEquals(MetadataSyncResult.Synced(emptySet()), sync.sync(key = key, overwrite = true))
                assertEquals(0, server.requestCount)
            }
        }

    @Test
    fun `a cover that fails to load is a warning and the other details are still saved`() =
        runTest {
            withMetadataFixture(this) {
                link(mangaBaka)
                server.enqueue(MockResponse.Builder().code(HTTP_NOT_FOUND).build())
                mangaBaka.details = TrackWorkMetadata(title = "Baka", coverUrl = server.url("/cover.png").toString())

                val result = sync.sync(key = key, overwrite = false) as MetadataSyncResult.Synced

                assertEquals(setOf(Field.TITLE), result.changed)
                assertEquals(1, result.warnings.size)
                assertTrue(result.isCoverMissed)
                assertEquals("Baka", edits()?.title)
                assertNull(custom.cover(key))
            }
        }

    @Test
    fun `a cover that fails to load gives way to the next best`() =
        runTest {
            withMetadataFixture(this) {
                val best = CoverCandidate(url = server.url("/best.png").toString(), width = 900, height = 1300)
                val next = CoverCandidate(url = server.url("/next.png").toString(), width = 700, height = 1000)

                link(mangaBaka)
                server.enqueue(MockResponse.Builder().code(HTTP_NOT_FOUND).build())
                server.enqueue(cover())
                mangaBaka.details = TrackWorkMetadata(coverUrl = next.url, covers = listOf(next, best))

                val result = sync.sync(key = key, overwrite = false) as MetadataSyncResult.Synced

                assertEquals(setOf(Field.COVER), result.changed)
                assertFalse(result.isCoverMissed)
                assertEquals("/best.png", server.takeRequest().url.encodedPath)
                assertEquals("/next.png", server.takeRequest().url.encodedPath)
                assertTrue(COVER.contentEquals(custom.cover(key)))
            }
        }

    @Test
    fun `a cover too large to keep is made smaller`() =
        runTest {
            withMetadataFixture(this) {
                link(mangaBaka)
                server.enqueue(cover(ByteArray(WorkCustomCover.MAX_BYTES + 1)))
                mangaBaka.details = TrackWorkMetadata(coverUrl = server.url("/huge.png").toString())
                shrinkCover = { COVER }

                assertEquals(
                    MetadataSyncResult.Synced(setOf(Field.COVER)),
                    sync.sync(key = key, overwrite = false),
                )
                assertTrue(COVER.contentEquals(custom.cover(key)))
            }
        }

    @Test
    fun `a cover the user picked stays, even when overwriting`() =
        runTest {
            withMetadataFixture(this) {
                link(mangaBaka)
                custom.edit(key = key, info = WorkCustomInfo(author = "Mine"), cover = CoverChange.Replace(NEW_COVER))
                mangaBaka.details = TrackWorkMetadata(authors = "A", coverUrl = server.url("/1.png").toString())

                assertEquals(
                    MetadataSyncResult.Synced(setOf(Field.AUTHORS)),
                    sync.sync(key = key, overwrite = true),
                )
                assertTrue(NEW_COVER.contentEquals(custom.cover(key)))
                assertEquals(0, server.requestCount)
            }
        }

    @Test
    fun `the sharpest cover wins when comparing them`() =
        runTest {
            withMetadataFixture(this) {
                link(aniList, mangaBaka)
                server.enqueue(cover())
                val small = TrackWorkMetadata.CoverCandidate(url = "https://small.test/c.png", width = 10, height = 15)
                val large =
                    TrackWorkMetadata
                        .CoverCandidate(url = server.url("/large.png").toString(), width = 100, height = 150)

                mangaBaka.details = TrackWorkMetadata(coverUrl = small.url, covers = listOf(small))
                aniList.details = TrackWorkMetadata(coverUrl = large.url, covers = listOf(large))

                sync.sync(key = key, overwrite = false)

                assertEquals("/large.png", server.takeRequest().url.encodedPath)
            }
        }

    @Test
    fun `pulling a work follows what an earlier sync wrote, the cover too`() =
        runTest {
            withMetadataFixture(this) {
                link(mangaBaka)
                server.enqueue(cover())
                server.enqueue(cover(NEW_COVER))
                mangaBaka.details =
                    TrackWorkMetadata(title = "First", coverUrl = server.url("/1.png").toString(), status = 2)
                sync.sync(key = key, overwrite = true)
                mangaBaka.details =
                    TrackWorkMetadata(title = "Second", coverUrl = server.url("/2.png").toString(), status = 2)

                assertEquals(MetadataSyncResult.Synced(setOf(Field.TITLE, Field.COVER)), sync.syncOnPull(key))
                assertEquals("Second", edits()?.title)
                assertTrue(NEW_COVER.contentEquals(custom.cover(key)))
            }
        }

    @Test
    fun `pulling a work leaves what the user wrote after the sync`() =
        runTest {
            withMetadataFixture(this) {
                link(mangaBaka)
                server.enqueue(cover())
                mangaBaka.details =
                    TrackWorkMetadata(title = "First", authors = "A", coverUrl = server.url("/1.png").toString())
                sync.sync(key = key, overwrite = true)
                custom.edit(
                    key = key,
                    info = WorkCustomInfo(title = "Mine", author = "A"),
                    cover = CoverChange.Replace(NEW_COVER),
                )
                mangaBaka.details =
                    TrackWorkMetadata(title = "Second", authors = "B", coverUrl = server.url("/2.png").toString())

                assertEquals(MetadataSyncResult.Synced(setOf(Field.AUTHORS)), sync.syncOnPull(key))
                assertEquals("Mine", edits()?.title)
                assertTrue(NEW_COVER.contentEquals(custom.cover(key)))
                assertEquals(1, server.requestCount)
            }
        }

    @Test
    fun `pulling a work that was never synced asks no tracker`() =
        runTest {
            withMetadataFixture(this) {
                link(mangaBaka)
                mangaBaka.details = TrackWorkMetadata(title = "First")

                assertNull(sync.syncOnPull(key))
                assertTrue(mangaBaka.asked.isEmpty())

                settings = settings.copy(isSyncingOnRefresh = true)

                assertEquals(MetadataSyncResult.Synced(setOf(Field.TITLE)), sync.syncOnPull(key))
            }
        }

    @Test
    fun `syncing the same cover again is no change`() =
        runTest {
            withMetadataFixture(this) {
                link(mangaBaka)
                server.enqueue(cover())
                server.enqueue(cover())
                mangaBaka.details = TrackWorkMetadata(coverUrl = server.url("/1.png").toString())
                sync.sync(key = key, overwrite = true)

                assertEquals(MetadataSyncResult.Synced(emptySet()), sync.sync(key = key, overwrite = true))
            }
        }

    @Test
    fun `an untracked tracker without an account is used on an exact title match`() =
        runTest {
            withMetadataFixture(this) {
                comicK.searchResults =
                    listOf(
                        TrackSearch(track = Track(syncId = 0, mediaId = 1, title = "Blue Period Side Story")),
                        TrackSearch(track = Track(syncId = 0, mediaId = 2, title = "Blue  period!")),
                    )
                comicK.details = TrackWorkMetadata(title = "Blue Period (ComicK)")

                sync.sync(key = key, overwrite = false)

                assertEquals(listOf("Blue Period"), comicK.searches)
                assertEquals(2L, comicK.asked.single().mediaId)
                assertEquals("Blue Period (ComicK)", edits()?.title)

                settings = settings.copy(isUsingAnonymousTrackers = false)

                assertEquals(MetadataSyncResult.NoSources, sync.sync(key = key, overwrite = true))
            }
        }

    @Test
    fun `every tracker failing fails the sync with their names`() =
        runTest {
            withMetadataFixture(this) {
                link(mangaBaka)
                settings = settings.copy(isUsingAnonymousTrackers = false)
                mangaBaka.details = TrackWorkMetadata(title = "Baka")
                mangaBaka.failure = TrackerException.Http(syncId = TrackerIds.MANGABAKA, code = HTTP_NOT_FOUND)

                val result = sync.sync(key = key, overwrite = false)

                assertTrue(result is MetadataSyncResult.Failed)
                assertTrue((result as MetadataSyncResult.Failed).reasons.single().startsWith("Sync 11: "))
            }
        }

    @Test
    fun `linking syncs only when the settings ask for it and the tracker provides details`() =
        runTest {
            withMetadataFixture(this) {
                link(mangaBaka)
                mangaBaka.details = TrackWorkMetadata(title = "Baka")

                assertNull(sync.syncAfterLink(key, TrackerIds.MANGABAKA))
                assertNull(edits())

                settings = settings.copy(isSyncingOnLink = true)

                assertNull(sync.syncAfterLink(key, TrackerIds.KOMGA))
                assertEquals(
                    MetadataSyncResult.Synced(setOf(Field.TITLE)),
                    sync.syncAfterLink(key, TrackerIds.MANGABAKA),
                )
                assertNull(sync.syncOnRefresh(key))
            }
        }

    @Suppress("MissingUseCall") // The buffer is the response body, which the server reads and closes.
    private fun cover(bytes: ByteArray = COVER): MockResponse =
        MockResponse.Builder().body(Buffer().write(bytes)).build()

    private companion object {
        const val HTTP_NOT_FOUND = 404

        val COVER = byteArrayOf(1, 2, 3, 4)
        val NEW_COVER = byteArrayOf(5, 6, 7, 8)
    }
}
