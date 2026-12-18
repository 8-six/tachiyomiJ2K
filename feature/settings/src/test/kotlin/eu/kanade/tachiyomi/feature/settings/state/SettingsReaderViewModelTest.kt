package eu.kanade.tachiyomi.feature.settings.state

import android.content.Context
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

        assertEquals(SettingsReaderState(), viewModel.state.value.reader)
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
        val rows = SettingsReaderToggle.entries.map { it.item } + SettingsReaderChoice.entries.map { it.item }

        assertEquals(SettingsReaderItems.all.toSet(), rows.toSet())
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
                    resources.getString(R.string.reader),
                    resources.getString(R.string.manga),
                ),
                resources.getString(R.string.paged),
            ),
            hit.breadcrumb,
        )
    }

    private fun viewModel() = SettingsViewModel(preferences, ShizukuInstallCheck { true })
}
