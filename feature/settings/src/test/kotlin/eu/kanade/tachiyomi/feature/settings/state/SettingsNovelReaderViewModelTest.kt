package eu.kanade.tachiyomi.feature.settings.state

import android.content.Context
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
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
class SettingsNovelReaderViewModelTest {
    private lateinit var preferences: Preferences

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        val shared = context.getSharedPreferences("settings-novel-${System.nanoTime()}", Context.MODE_PRIVATE)

        preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
    }

    @Test
    fun `a fresh install shows j2k's novel defaults and nothing changed`() {
        val state = viewModel().state.value

        assertEquals(SettingsNovelState(), state.novel)
        assertEquals(18, state.novel.value(SettingsNovelChoice.TEXT_SIZE))
        assertEquals(20, state.novel.value(SettingsNovelChoice.HORIZONTAL_MARGIN))
        assertTrue(state.novel.isOn(SettingsNovelToggle.HYPHENATION))
        assertTrue(state.modifiedKeys.isEmpty())
    }

    @Test
    fun `every novel row edits a key the bindings hold and the reader stores`() {
        val keys = SettingsPreferenceBindings(preferences).keys
        val rows = SettingsNovelToggle.entries.map { it.item } + SettingsNovelChoice.entries.map { it.item }
        val stored =
            with(preferences) {
                setOf(
                    novelReadingMode(),
                    novelPageAnimation(),
                    novelKeepScreenOn(),
                    novelTheme(),
                    novelFont(),
                    novelTextSize(),
                    novelLineHeight(),
                    novelLetterSpacing(),
                    novelAlignment(),
                    novelHyphenation(),
                    novelBionicReading(),
                    novelParagraphSpacing(),
                    novelParagraphIndent(),
                    novelHorizontalMargin(),
                    novelVerticalMargin(),
                    novelAutoScrollSpeed(),
                    novelVolumeKeys(),
                    novelVolumeKeysInverted(),
                ).map { preference -> preference.key() }
            }

        assertEquals(SettingsNovelItems.all.toSet(), rows.toSet())
        assertEquals(stored.toSet(), SettingsNovelItems.keys)
        assertTrue(rows.all { row -> row.key in keys && row.section == SettingsSection.READER })
    }

    @Test
    fun `a switch and a size write the novel keys and mark the rows`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.NovelToggleChanged(SettingsNovelToggle.BIONIC_READING, isEnabled = true))
        viewModel.onEvent(SettingsEvent.NovelChoiceChanged(SettingsNovelChoice.LINE_HEIGHT, value = 20))

        assertTrue(preferences.novelBionicReading().get())
        assertEquals(20, preferences.novelLineHeight().get())
        assertEquals(
            setOf(SettingsNovelItems.bionicReading.key, SettingsNovelItems.lineHeight.key),
            viewModel.state.value.modifiedKeys,
        )
    }

    @Test
    fun `the font row stores the font's name and an unknown name reads as the system font`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.NovelChoiceChanged(SettingsNovelChoice.FONT, value = 3))

        assertEquals("nunito", preferences.novelFont().get())
        assertEquals(setOf(SettingsNovelItems.font.key), viewModel.state.value.modifiedKeys)

        preferences.novelFont().set("imported-font.ttf")

        val reopened = viewModel().state.value.novel

        assertEquals(0, reopened.value(SettingsNovelChoice.FONT))
    }

    @Test
    fun `alignment keeps the old justify flag in step and restore clears both`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.NovelChoiceChanged(SettingsNovelChoice.ALIGNMENT, value = 3))

        assertEquals(3, preferences.novelAlignment().get())
        assertTrue(preferences.novelJustify().get())

        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsNovelItems.alignment.key))

        assertFalse(preferences.novelJustify().get())
        assertEquals(
            0,
            viewModel.state.value.novel
                .value(SettingsNovelChoice.ALIGNMENT),
        )
        assertTrue(
            viewModel.state.value.modifiedKeys
                .isEmpty(),
        )
    }

    @Test
    fun `a change made in the novel reader sheet shows here and restore puts the default back`() {
        val viewModel = viewModel()

        preferences.novelTextSize().set(24)

        assertEquals(
            24,
            viewModel.state.value.novel
                .value(SettingsNovelChoice.TEXT_SIZE),
        )
        assertEquals(setOf(SettingsNovelItems.textSize.key), viewModel.state.value.modifiedKeys)

        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsNovelItems.textSize.key))

        assertEquals(18, preferences.novelTextSize().get())
        assertTrue(
            viewModel.state.value.modifiedKeys
                .isEmpty(),
        )
    }

    private fun viewModel() = SettingsViewModel(preferences, ShizukuInstallCheck { true })
}
