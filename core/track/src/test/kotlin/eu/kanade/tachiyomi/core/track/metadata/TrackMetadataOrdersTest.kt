package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TrackMetadataOrdersTest {
    @Test
    fun `a saved order round-trips in J2K's format`() {
        val items = TrackMetadataOrders.trackers(value = "2,!11,12,1,3,4,5,7,10")

        assertEquals("2,!11,12,1,3,4,5,7,10", OrderedSelection.encode(items))
    }

    @Test
    fun `unknown entries are dropped and new ones follow the defaults at the end`() {
        val items =
            OrderedSelection.decode(
                value = "b,gone,!a",
                all = listOf("a", "b", "c", "d"),
                defaults = OrderedSelection.Defaults(order = listOf("a", "b", "c", "d"), enabled = setOf("c")),
            )

        assertEquals(
            listOf(
                OrderedSelection.Item("b", isEnabled = true),
                OrderedSelection.Item("a", isEnabled = false),
                OrderedSelection.Item("c", isEnabled = true),
                OrderedSelection.Item("d", isEnabled = false),
            ),
            items,
        )
    }

    @Test
    fun `until saved the trackers follow J2K's priority, preferred tracker and switches`() {
        val items =
            TrackMetadataOrders.trackers(
                value = "",
                preferred = TrackerIds.KITSU,
                isEnabled = { it != TrackerIds.HIKKA },
            )
        val settings = TrackMetadataSettings(trackers = items)

        assertEquals(TrackerIds.KITSU, settings.trackerOrder.first())
        assertEquals(TrackMetadataOrders.TRACKER_PRIORITY - TrackerIds.KITSU, settings.trackerOrder.drop(1))
        assertFalse(settings.isTrackerEnabled(TrackerIds.HIKKA))
        assertTrue(settings.isTrackerEnabled(TrackerIds.KITSU))
        // Enhanced trackers aren't ordered and are never turned off here.
        assertTrue(settings.isTrackerEnabled(TrackerIds.KOMGA))
    }

    @Test
    fun `title styles start from J2K's single style`() {
        val keys = TrackMetadataOrders.titles(value = "", style = MetadataOptions.TITLE_NATIVE).map { it.key }

        assertEquals(MetadataOptions.orderFor(MetadataOptions.TITLE_NATIVE), keys)
        assertEquals(
            listOf(MetadataOptions.TITLE_ROMAJI),
            TrackMetadataOrders.enabledKeys(TrackMetadataOrders.titles(value = "romaji,!english,!native")),
        )
    }

    @Test
    fun `MangaBaka's languages start from J2K's single language`() {
        val titles = TrackMetadataOrders.mangaBakaTitles(value = "", language = "fr")
        val covers = TrackMetadataOrders.mangaBakaCoverLanguages(value = "")

        assertEquals("fr", titles.first().key)
        assertTrue(titles.first().isEnabled)
        assertEquals(MangaBakaMetadataOptions.TITLE_CHOICES.toSet(), titles.map { it.key }.toSet())
        assertTrue(TrackMetadataOrders.enabledKeys(covers).isEmpty())
        assertEquals(
            listOf("ja"),
            TrackMetadataOrders.enabledKeys(TrackMetadataOrders.mangaBakaCoverLanguages(value = "", language = "ja")),
        )
    }

    @Test
    fun `a tracker's fields are those synced that it may provide`() {
        val settings =
            TrackMetadataSettings(
                fields = setOf(TrackWorkMetadata.Field.TITLE, TrackWorkMetadata.Field.COVER),
                trackerFields = mapOf(TrackerIds.COMICK to setOf(TrackWorkMetadata.Field.COVER)),
            )

        assertEquals(setOf(TrackWorkMetadata.Field.COVER), settings.fieldsOf(TrackerIds.COMICK))
        assertEquals(settings.fields, settings.fieldsOf(TrackerIds.ANILIST))
    }
}
