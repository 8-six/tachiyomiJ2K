package eu.kanade.tachiyomi.feature.settings.state

import android.content.Context
import android.os.Looper
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.FlashColor
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.preferences.TappingInvertMode
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class SettingsReaderViewModelTest {
    private lateinit var preferences: Preferences

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        val shared = context.getSharedPreferences("settings-reader-${System.nanoTime()}", Context.MODE_PRIVATE)

        preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
    }

    @Test
    fun `a fresh install shows the stored defaults, which are j2k's, and nothing changed`() {
        val viewModel = viewModel()

        assertEquals(
            SettingsReaderState(),
            viewModel.state.value.reader
                .copy(isHdrAvailable = false, isLutAvailable = false),
        )
        assertEquals(
            2,
            viewModel.state.value.reader
                .value(SettingsReaderChoice.READING_MODE),
        )
        assertEquals(
            8,
            viewModel.state.value.reader
                .value(SettingsReaderChoice.ORIENTATION),
        )
        assertTrue(
            viewModel.state.value.reader
                .isOn(SettingsReaderToggle.SKIP_FILTERED),
        )
        assertTrue(
            viewModel.state.value.modifiedKeys
                .isEmpty(),
        )
    }

    @Test
    fun `every reader row edits a key the bindings hold`() {
        val keys = SettingsPreferenceBindings(preferences).keys
        val rows =
            SettingsReaderToggle.entries.map { it.item } + SettingsReaderChoice.entries.map { it.item } +
                SettingsReaderSet.entries.map { it.item }

        // The LUT row only picks a file, so it has no preference of its own.
        assertEquals(SettingsReaderItems.all.toSet() - SettingsReaderItems.lut, rows.toSet())
        assertTrue(rows.all { row -> row.key in keys && row.section == SettingsSection.READER })
    }

    @Test
    fun `a switch and a number write j2k's keys and mark the rows`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.ReaderToggleChanged(SettingsReaderToggle.FULLSCREEN, isEnabled = false))
        viewModel.onEvent(SettingsEvent.ReaderChoiceChanged(SettingsReaderChoice.ORIENTATION, value = 16))
        viewModel.onEvent(SettingsEvent.ReaderChoiceChanged(SettingsReaderChoice.PAGE_GAP, value = 8))

        assertFalse(preferences.fullscreen().get())
        assertEquals(16, preferences.defaultOrientationType().get())
        assertEquals(8, preferences.webtoonPageGap().get())
        assertEquals(
            setOf(PreferenceKeys.FULLSCREEN, PreferenceKeys.DEFAULT_ORIENTATION_TYPE, PreferenceKeys.WEBTOON_PAGE_GAP),
            viewModel.state.value.modifiedKeys,
        )
    }

    @Test
    fun `chapter transition writes j2k's key and search finds its row`() {
        val viewModel = viewModel()

        viewModel.onEvent(
            SettingsEvent.ReaderToggleChanged(SettingsReaderToggle.ALWAYS_SHOW_CHAPTER_TRANSITION, isEnabled = false),
        )

        assertFalse(preferences.alwaysShowChapterTransition().get())
        assertEquals(
            setOf(PreferenceKeys.ALWAYS_SHOW_CHAPTER_TRANSITION),
            viewModel.state.value.modifiedKeys,
        )

        val resources = RuntimeEnvironment.getApplication().resources
        val hit = settingsSearchIndex(resources).search("chapter transition").first()

        assertEquals(SettingsReaderItems.chapterTransition.key, hit.key)
        assertEquals("Reading > Manga > Reading", hit.breadcrumb)
    }

    @Test
    fun `the enum rows store the enum the reader reads`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.ReaderChoiceChanged(SettingsReaderChoice.PAGER_INVERT_TAPS, value = 3))
        viewModel.onEvent(SettingsEvent.ReaderChoiceChanged(SettingsReaderChoice.WEBTOON_INVERT_TAPS, value = 1))
        viewModel.onEvent(SettingsEvent.ReaderChoiceChanged(SettingsReaderChoice.FLASH_COLOR, value = 2))
        viewModel.onEvent(SettingsEvent.ReaderChoiceChanged(SettingsReaderChoice.HIDE_THRESHOLD, value = 0))

        assertEquals(TappingInvertMode.BOTH, preferences.pagerNavInverted().get())
        assertEquals(TappingInvertMode.HORIZONTAL, preferences.webtoonNavInverted().get())
        assertEquals(FlashColor.WHITE_BLACK, preferences.flashColor().get())
        assertEquals(PreferenceValues.ReaderHideThreshold.HIGHEST, preferences.webtoonReaderHideThreshold().get())
        assertEquals(
            3,
            viewModel.state.value.reader
                .value(SettingsReaderChoice.PAGER_INVERT_TAPS),
        )
    }

    @Test
    fun `a change made in the reader sheet shows here and restore puts the default back`() {
        val viewModel = viewModel()

        preferences.cropBorders().set(true)

        assertTrue(
            viewModel.state.value.reader
                .isOn(SettingsReaderToggle.PAGER_CROP_BORDERS),
        )
        assertEquals(setOf(PreferenceKeys.CROP_BORDERS), viewModel.state.value.modifiedKeys)

        viewModel.onEvent(SettingsEvent.RestoreDefault(PreferenceKeys.CROP_BORDERS))

        assertFalse(preferences.cropBorders().get())
        assertFalse(
            viewModel.state.value.reader
                .isOn(SettingsReaderToggle.PAGER_CROP_BORDERS),
        )
        assertTrue(
            viewModel.state.value.modifiedKeys
                .isEmpty(),
        )
    }

    @Test
    fun `search finds a reader row under its tab and category`() {
        val resources = RuntimeEnvironment.getApplication().resources
        val hit = settingsSearchIndex(resources).search("crop borders").first()

        assertEquals(SettingsSection.READER, hit.section)
        assertEquals(SettingsReaderItems.pagerCropBorders.key, hit.key)
        assertEquals(
            resources.getString(
                R.string.search_breadcrumb,
                resources.getString(
                    R.string.search_breadcrumb,
                    resources.getString(R.string.settings_reading),
                    resources.getString(R.string.manga),
                ),
                resources.getString(R.string.paged),
            ),
            hit.breadcrumb,
        )
    }

    @Test
    fun `the button row keeps the stored buttons it does not offer`() {
        val viewModel = viewModel()
        val set = SettingsReaderSet.BOTTOM_BUTTONS

        // A value this build does not know, as a newer backup could bring.
        preferences.readerBottomButtons().set(setOf("xx", "wb"))
        val values = set.merge(stored = preferences.readerBottomButtons().get(), picked = setOf("rot", "cbp"))

        viewModel.onEvent(SettingsEvent.ReaderSetChanged(set, values))

        assertEquals(setOf("xx", "rot", "cbp"), preferences.readerBottomButtons().get())
        assertEquals(
            setOf("xx", "rot", "cbp"),
            viewModel.state.value.reader
                .values(set),
        )
        assertEquals(setOf(PreferenceKeys.READER_BOTTOM_BUTTONS), viewModel.state.value.modifiedKeys)
    }

    @Test
    fun `the vertical seekbar rows write j2k's modes, height and side`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.ReaderSetChanged(SettingsReaderSet.VERTICAL_SEEKBAR_MODES, setOf("1")))
        viewModel.onEvent(SettingsEvent.ReaderChoiceChanged(SettingsReaderChoice.VERTICAL_SEEKBAR_HEIGHT, value = 80))
        viewModel.onEvent(SettingsEvent.ReaderChoiceChanged(SettingsReaderChoice.VERTICAL_SEEKBAR_SIDE, value = 1))

        assertEquals(setOf("1"), preferences.readerVerticalSeekbarModes().get())
        assertEquals(80, preferences.readerVerticalSeekbarHeightPercent().get())
        assertTrue(preferences.readerVerticalSeekbarDockLeft().get())
        assertEquals(
            1,
            viewModel.state.value.reader
                .value(SettingsReaderChoice.VERTICAL_SEEKBAR_SIDE),
        )

        viewModel.onEvent(SettingsEvent.RestoreDefault(PreferenceKeys.READER_VERTICAL_SEEKBAR_DOCK_LEFT))

        assertFalse(preferences.readerVerticalSeekbarDockLeft().get())
        assertEquals(
            0,
            viewModel.state.value.reader
                .value(SettingsReaderChoice.VERTICAL_SEEKBAR_SIDE),
        )
    }

    @Test
    fun `hdr and save pages separately write the keys the reader and page saving read`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.ReaderToggleChanged(SettingsReaderToggle.HDR, isEnabled = true))
        viewModel.onEvent(
            SettingsEvent.ReaderToggleChanged(SettingsReaderToggle.SAVE_PAGES_SEPARATELY, isEnabled = true),
        )

        assertTrue(preferences.readerHdr().get())
        assertTrue(preferences.folderPerManga().get())
    }

    @Test
    fun `a loaded lut is named and turned on, as in j2k`() {
        val viewModel = viewModel(importer = SettingsLutImporter { uri -> "warm.cube".takeIf { uri.endsWith("1") } })

        viewModel.onEvent(SettingsEvent.ReaderLutFileChosen("content://lut/1"))
        idle()

        assertEquals("warm.cube", preferences.readerLutName().get())
        assertTrue(preferences.readerLutEnabled().get())
        assertEquals("warm.cube", viewModel.state.value.reader.lutName)
        assertEquals(SettingsLutStatus.LOADED, viewModel.state.value.reader.lutStatus)
    }

    @Test
    fun `a file that is not a lut changes nothing and says so`() {
        val viewModel = viewModel(importer = SettingsLutImporter { error("unreadable") })

        viewModel.onEvent(SettingsEvent.ReaderLutFileChosen("content://lut/2"))
        idle()

        assertEquals("", preferences.readerLutName().get())
        assertFalse(preferences.readerLutEnabled().get())
        assertEquals(SettingsLutStatus.INVALID, viewModel.state.value.reader.lutStatus)
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun viewModel(importer: SettingsLutImporter = SettingsLutImporter { null }) =
        SettingsViewModel(preferences, ShizukuInstallCheck { true }, lutImporter = importer)
}
