package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.metadata.MetadataApply
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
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

    private fun viewModel() = TrackerDetailsViewModel(TrackerDetailsPreferences(preferences))

    @Test
    fun `starts from J2K's defaults`() {
        val settings = viewModel().state.value.settings

        assertEquals(
            setOf(
                TrackerDetailsSwitch.ANONYMOUS_TRACKERS,
                TrackerDetailsSwitch.FILL_GAPS,
                TrackerDetailsSwitch.SERIES_TYPE_TAG,
                TrackerDetailsSwitch.HIDE_SPOILER_TAGS,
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
}
