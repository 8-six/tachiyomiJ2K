package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class BasicMetadataTest {
    @Test
    fun `a search result gives its title, summary, cover, status and type`() {
        val search =
            TrackSearch(
                track = Track(syncId = 12, mediaId = 77, title = "Title"),
                coverUrl = "https://img/cover.jpg",
                summary = "<p>Line</p>[i]more[/i]",
                publishingStatus = "Ongoing",
                publishingType = "kr",
            )

        assertEquals(
            TrackWorkMetadata(
                remoteId = 77,
                title = "Title",
                coverUrl = "https://img/cover.jpg",
                description = "Line\n\nmore",
                status = WorkPublishingStatus.ONGOING,
                seriesType = TrackWorkMetadata.SeriesType.MANHWA,
            ),
            search.toBasicMetadata(),
        )
    }

    @Test
    fun `what a search result lacks is null`() {
        val metadata = TrackSearch(track = Track(syncId = 12, title = " ")).toBasicMetadata()

        assertEquals(0L, metadata.remoteId)
        assertNull(metadata.title)
        assertNull(metadata.coverUrl)
        assertNull(metadata.description)
        assertNull(metadata.status)
        assertNull(metadata.seriesType)
    }
}
