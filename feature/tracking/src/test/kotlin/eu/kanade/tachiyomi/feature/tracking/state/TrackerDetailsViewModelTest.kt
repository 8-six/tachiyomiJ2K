package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.MetadataApply
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.OrderedSelection
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.metadata.fieldsOf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class TrackerDetailsViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val store = FakePreferenceStore()
    private val preferences =
        Preferences(store = store, defaults = PreferenceDefaults(isDynamicColorAvailable = false))

    private val catalog =
        TrackerCatalog(
            services = listOf(FakeTracker(id = TrackerIds.ANILIST, store = MemoryTrackStore(), name = "AniList")),
            sources = FakeTrackerSources(),
        )

    private fun viewModel() = TrackerDetailsViewModel(TrackerDetailsPreferences(preferences), catalog)

    private fun TrackerDetailsViewModel.items(order: TrackerDetailsOrder) = state.value.settings.items(order)

    @Test
    fun `starts from the defaults`() {
        val settings = viewModel().state.value.settings

        assertEquals(
            setOf(
                TrackerDetailsSwitch.ANONYMOUS_TRACKERS,
                TrackerDetailsSwitch.FILL_GAPS,
                TrackerDetailsSwitch.COMICK_LATEST_COVER,
                TrackerDetailsSwitch.SERIES_TYPE_TAG,
                TrackerDetailsSwitch.HIDE_SPOILER_TAGS,
                TrackerDetailsSwitch.MANGABAKA_COVER_SAFE_ONLY,
                TrackerDetailsSwitch.MANGABAKA_HIDE_SPOILER_TAGS,
            ),
            settings.enabled,
        )
        assertEquals(TrackWorkMetadata.Field.entries.toSet(), settings.syncedFields)
        assertEquals(TrackPreferenceKeys.COVER_BEST_QUALITY, settings.coverSelection)
        assertEquals(MetadataApply.TAGS_REPLACE, settings.tagsMode)
        assertEquals(50, settings.minTagRank)
    }

    @Test
    fun `reads values a J2K backup restored`() {
        store.put(key = TrackPreferenceKeys.METADATA_AUTO_SYNC, value = true)
        store.put(key = TrackPreferenceKeys.HIDE_SPOILER_TAGS, value = false)
        store.put(key = TrackPreferenceKeys.METADATA_SYNC_FIELDS, value = setOf("cover", "tags"))
        store.put(key = TrackPreferenceKeys.METADATA_TAGS_MODE, value = MetadataApply.TAGS_ADD)
        store.put(key = TrackPreferenceKeys.ANILIST_MIN_TAG_RANK, value = 70)

        val settings = viewModel().state.value.settings

        assertTrue(settings.isEnabled(TrackerDetailsSwitch.AUTO_SYNC))
        assertFalse(settings.isEnabled(TrackerDetailsSwitch.HIDE_SPOILER_TAGS))
        assertEquals(setOf(TrackWorkMetadata.Field.COVER, TrackWorkMetadata.Field.TAGS), settings.syncedFields)
        assertEquals(MetadataApply.TAGS_ADD, settings.tagsMode)
        assertEquals(70, settings.minTagRank)
    }

    @Test
    fun `a switch writes its J2K key`() {
        val viewModel = viewModel()

        viewModel.onEvent(TrackerDetailsEvent.Toggled(TrackerDetailsSwitch.OVERWRITE_EDITS, isEnabled = true))
        viewModel.onEvent(TrackerDetailsEvent.Toggled(TrackerDetailsSwitch.FILL_GAPS, isEnabled = false))

        assertEquals(true, store.raw()[TrackPreferenceKeys.METADATA_OVERWRITE_EDITS])
        assertEquals(false, store.raw()[TrackPreferenceKeys.METADATA_FILL_GAPS])
        assertTrue(
            viewModel.state.value.settings
                .isEnabled(TrackerDetailsSwitch.OVERWRITE_EDITS),
        )
        assertFalse(
            viewModel.state.value.settings
                .isEnabled(TrackerDetailsSwitch.FILL_GAPS),
        )
    }

    @Test
    fun `picking every field stores none, as J2K stores all`() {
        val viewModel = viewModel()

        viewModel.onEvent(TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.FIELDS))
        viewModel.onEvent(TrackerDetailsEvent.FieldsPicked(setOf("title", "cover")))

        assertEquals(setOf("title", "cover"), store.raw()[TrackPreferenceKeys.METADATA_SYNC_FIELDS])
        assertNull(viewModel.state.value.dialog)

        viewModel.onEvent(
            TrackerDetailsEvent.FieldsPicked(
                TrackWorkMetadata.Field.entries
                    .map { it.key }
                    .toSet(),
            ),
        )

        assertEquals(emptySet<String>(), store.raw()[TrackPreferenceKeys.METADATA_SYNC_FIELDS])
        assertEquals(TrackWorkMetadata.Field.entries.toSet(), viewModel.state.value.settings.syncedFields)
    }

    @Test
    fun `a tracker's details keep their J2K key, also while it is turned off`() {
        val key = TrackPreferenceKeys.metadataTrackerFields(TrackerIds.KITSU)
        val viewModel = viewModel()

        viewModel.onEvent(TrackerDetailsEvent.TrackerOpened(TrackerIds.KITSU))
        assertEquals(TrackerIds.KITSU, viewModel.state.value.openTracker)
        viewModel.onEvent(TrackerDetailsEvent.TrackerSaved(TrackerIds.KITSU, isUsed = true, fields = setOf("title")))

        assertEquals("tracker_metadata_fields_3", key)
        assertEquals(setOf("title"), store.raw()[key])
        assertNull(viewModel.state.value.dialog)
        assertNull(store.raw()[TrackPreferenceKeys.METADATA_TRACKER_ORDER])
        assertEquals(
            setOf(TrackWorkMetadata.Field.TITLE),
            viewModel.state.value.settings
                .metadataSettings()
                .fieldsOf(TrackerIds.KITSU),
        )

        viewModel.onEvent(TrackerDetailsEvent.TrackerSaved(TrackerIds.KITSU, isUsed = false, fields = emptySet()))
        assertEquals(setOf("title"), store.raw()[key])
        assertEquals(
            listOf(TrackerIds.KITSU.toString()),
            viewModel.state.value.settings
                .items(TrackerDetailsOrder.TRACKERS)
                .filterNot { it.isEnabled }
                .map { it.key },
        )

        val all = TrackWorkMetadata.Field.entries.mapTo(mutableSetOf()) { it.key }

        viewModel.onEvent(TrackerDetailsEvent.TrackerSaved(TrackerIds.KITSU, isUsed = true, fields = all))
        assertEquals(emptySet<String>(), store.raw()[key])
    }

    @Test
    fun `restoring the defaults forgets every option`() {
        val viewModel = viewModel()

        viewModel.onEvent(TrackerDetailsEvent.FieldsPicked(setOf("title")))
        viewModel.onEvent(TrackerDetailsEvent.Toggled(TrackerDetailsSwitch.AUTO_SYNC, isEnabled = true))
        viewModel.onEvent(TrackerDetailsEvent.TrackerSaved(TrackerIds.KITSU, isUsed = false, fields = emptySet()))
        viewModel.onEvent(TrackerDetailsEvent.MangaBakaPicked(MangaBakaDetails(coverMode = "default")))
        assertEquals(true, viewModel.state.value.settings.isModified)

        viewModel.onEvent(TrackerDetailsEvent.Restored)

        assertEquals(emptyMap<String, Any>(), store.raw())
        assertEquals(false, viewModel.state.value.settings.isModified)
    }

    @Test
    fun `pickers write the cover choice, tags mode and a bounded tag relevance`() {
        val viewModel = viewModel()

        viewModel.onEvent(TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.MIN_TAG_RANK))
        assertEquals(TrackerDetailsDialog.MIN_TAG_RANK, viewModel.state.value.dialog)

        viewModel.onEvent(TrackerDetailsEvent.MinTagRankPicked(120))
        viewModel.onEvent(TrackerDetailsEvent.CoverSelectionPicked(TrackPreferenceKeys.COVER_FIRST_TRACKER))
        viewModel.onEvent(TrackerDetailsEvent.TagsModePicked(MetadataApply.TAGS_ADD))

        val settings = viewModel.state.value.settings

        assertNull(viewModel.state.value.dialog)
        assertEquals(TrackerDetailsPreferences.MAX_TAG_RANK, settings.minTagRank)
        assertEquals(TrackPreferenceKeys.COVER_FIRST_TRACKER, store.raw()[TrackPreferenceKeys.METADATA_COVER_SELECTION])
        assertEquals(MetadataApply.TAGS_ADD, store.raw()[TrackPreferenceKeys.METADATA_TAGS_MODE])
    }

    @Test
    fun `the tracker order starts from J2K's preferred tracker and per-tracker switches`() {
        store.put(key = TrackPreferenceKeys.PREFERRED_METADATA_TRACKER, value = TrackerIds.ANILIST.toString())
        store.put(key = TrackPreferenceKeys.metadataTrackerEnabled(TrackerIds.KITSU), value = false)

        val viewModel = viewModel()
        val trackers = viewModel.items(TrackerDetailsOrder.TRACKERS)

        assertEquals(TrackerIds.ANILIST.toString(), trackers.first().key)
        assertFalse(trackers.single { it.key == TrackerIds.KITSU.toString() }.isEnabled)
        assertEquals("AniList", viewModel.state.value.trackerNames[TrackerIds.ANILIST.toString()])
        assertEquals(trackers, viewModel.state.value.settings.orderDefaults[TrackerDetailsOrder.TRACKERS])
    }

    @Test
    fun `a saved order is stored as J2K's ordered selection and read back`() {
        val viewModel = viewModel()
        val saved =
            listOf(
                OrderedSelection.Item(MetadataOptions.TITLE_NATIVE, isEnabled = true),
                OrderedSelection.Item(MetadataOptions.TITLE_ENGLISH, isEnabled = false),
                OrderedSelection.Item(MetadataOptions.TITLE_ROMAJI, isEnabled = true),
            )

        viewModel.onEvent(TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.TITLE_ORDER))
        viewModel.onEvent(TrackerDetailsEvent.OrderSaved(TrackerDetailsOrder.TITLES, saved))

        assertEquals("native,!english,romaji", store.raw()[TrackPreferenceKeys.TITLE_ORDER])
        assertEquals(saved, viewModel.items(TrackerDetailsOrder.TITLES))
        assertNull(viewModel.state.value.dialog)
        assertEquals(
            listOf(MetadataOptions.TITLE_NATIVE, MetadataOptions.TITLE_ROMAJI),
            viewModel.state.value.settings
                .metadataOptions()
                .titleOrder,
        )
    }

    @Test
    fun `an order with too few entries on is not saved, but trackers may all be off`() {
        val viewModel = viewModel()
        val titlesOff = viewModel.items(TrackerDetailsOrder.TITLES).map { it.copy(isEnabled = false) }
        val trackersOff = viewModel.items(TrackerDetailsOrder.TRACKERS).map { it.copy(isEnabled = false) }

        viewModel.onEvent(TrackerDetailsEvent.OrderSaved(TrackerDetailsOrder.TITLES, titlesOff))
        viewModel.onEvent(TrackerDetailsEvent.OrderSaved(TrackerDetailsOrder.TRACKERS, trackersOff))

        assertNull(store.raw()[TrackPreferenceKeys.TITLE_ORDER])
        assertTrue(
            viewModel.state.value.settings
                .metadataSettings()
                .trackers
                .none { it.isEnabled },
        )
    }

    @Test
    fun `MangaBaka details read J2K's older single choices until an order is saved`() {
        store.put(key = TrackPreferenceKeys.MANGABAKA_TITLE_LANGUAGE, value = "pt-br")
        store.put(key = TrackPreferenceKeys.MANGABAKA_COVER_LANGUAGE, value = "ja")

        val details = viewModel().state.value.settings
        val options = details.mangaBakaOptions()

        assertEquals("pt-br", options.titleLanguages.first())
        assertEquals(listOf("ja"), options.coverLanguages)
        assertEquals(MangaBakaMetadataOptions.COVER_LATEST, options.coverMode)
        assertTrue(options.isCoverSafeOnly)
    }

    @Test
    fun `MangaBaka pickers write their keys and every tag group is stored as none`() {
        val viewModel = viewModel()
        val details = viewModel.state.value.settings.mangaBaka

        viewModel.onEvent(
            TrackerDetailsEvent.MangaBakaPicked(
                details.copy(
                    coverMode = MangaBakaMetadataOptions.COVER_DEFAULT,
                    coverType = MangaBakaDetails.COVER_TYPE_VOLUME,
                    tagCategories = setOf(MangaBakaMetadataOptions.TAG_GENRES),
                ),
            ),
        )

        assertEquals(MangaBakaMetadataOptions.COVER_DEFAULT, store.raw()[TrackPreferenceKeys.MANGABAKA_COVER_MODE])
        assertEquals(MangaBakaDetails.COVER_TYPE_VOLUME, store.raw()[TrackPreferenceKeys.MANGABAKA_COVER_TYPE])
        assertEquals(
            setOf(MangaBakaMetadataOptions.TAG_GENRES),
            store.raw()[TrackPreferenceKeys.MANGABAKA_TAG_CATEGORIES],
        )
        assertFalse(
            viewModel.state.value.settings.mangaBaka
                .isFilteringCovers,
        )

        viewModel.onEvent(
            TrackerDetailsEvent
                .MangaBakaPicked(details.copy(tagCategories = MangaBakaMetadataOptions.TAG_CATEGORIES.toSet())),
        )

        assertEquals(emptySet<String>(), store.raw()[TrackPreferenceKeys.MANGABAKA_TAG_CATEGORIES])
    }

    @Test
    fun `the sync settings follow the switches and per-tracker fields`() {
        store.put(key = TrackPreferenceKeys.metadataTrackerFields(TrackerIds.COMICK), value = setOf("cover"))
        store.put(key = TrackPreferenceKeys.METADATA_COVER_SELECTION, value = TrackPreferenceKeys.COVER_FIRST_TRACKER)
        store.put(key = TrackPreferenceKeys.METADATA_AUTO_SYNC_ON_REFRESH, value = true)

        val details = viewModel().state.value.settings
        val settings = details.metadataSettings()

        assertEquals(setOf(TrackWorkMetadata.Field.COVER), settings.fieldsOf(TrackerIds.COMICK))
        assertEquals(TrackWorkMetadata.Field.entries.toSet(), settings.fieldsOf(TrackerIds.ANILIST))
        assertFalse(settings.isPickingBestCover)
        assertTrue(settings.isSyncingOnRefresh)
        assertFalse(settings.isSyncingOnLink)
    }
}
