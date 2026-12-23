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
        val rows =
            SettingsNovelToggle.entries.map { it.item } + SettingsNovelChoice.entries.map { it.item } +
                SettingsNovelColor.entries.map { it.item } + SettingsNovelItems.font
        val stored =
            with(preferences) {
                setOf(
                    novelReadingMode(),
                    novelPageAnimation(),
                    novelKeepScreenOn(),
                    novelTheme(),
                    novelCustomBackground(),
                    novelCustomText(),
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

        assertEquals(SettingsNovelItems.keys - SettingsNovelItems.actionKeys, rows.map { it.key }.toSet())
        assertEquals(stored.toSet(), SettingsNovelItems.keys - SettingsNovelItems.actionKeys)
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
    fun `the custom colors write j2k's keys and restore puts its defaults back`() {
        val viewModel = viewModel()

        assertEquals(
            preferences.novelCustomBackground().defaultValue(),
            viewModel.state.value.novel
                .color(SettingsNovelColor.BACKGROUND),
        )

        viewModel.onEvent(SettingsEvent.NovelColorChanged(SettingsNovelColor.BACKGROUND, value = -1))
        viewModel.onEvent(SettingsEvent.NovelColorChanged(SettingsNovelColor.TEXT, value = -16_777_216))

        assertEquals(-1, preferences.novelCustomBackground().get())
        assertEquals(-16_777_216, preferences.novelCustomText().get())
        assertEquals(
            setOf(SettingsNovelItems.customBackground.key, SettingsNovelItems.customText.key),
            viewModel.state.value.modifiedKeys,
        )

        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsNovelItems.customText.key))

        assertEquals(
            0,
            viewModel.state.value.novel
                .color(SettingsNovelColor.TEXT),
        )
    }

    @Test
    fun `the font row stores the font's name and shows one the reader sheet picked`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.NovelFontChanged("nunito"))

        assertEquals("nunito", preferences.novelFont().get())
        assertEquals(setOf(SettingsNovelItems.font.key), viewModel.state.value.modifiedKeys)

        preferences.novelFont().set("file:Book.ttf")

        assertEquals("file:Book.ttf", viewModel.state.value.novel.font)
    }

    @Test
    fun `an imported font is listed and becomes the reader's font`() {
        val fonts = FakeNovelFonts(SettingsNovelFont(name = "Zebra.ttf", label = "Zebra"))
        val viewModel = viewModel(fonts)

        viewModel.onEvent(SettingsEvent.NovelFontsRequested)
        viewModel.onEvent(SettingsEvent.NovelFontFileChosen("content://docs/Book.ttf"))

        val novel = viewModel.state.value.novel

        assertEquals("file:Book.ttf", preferences.novelFont().get())
        assertEquals("file:Book.ttf", novel.font)
        assertEquals(listOf("Book", "Zebra"), novel.importedFonts.map { it.label })
        assertEquals(SettingsNovelFontStatus.IMPORTED, novel.fontStatus)
    }

    @Test
    fun `opening the search loads what the other pages load`() {
        val book = SettingsNovelFont(name = "Book.ttf", label = "Book")
        val viewModel =
            SettingsViewModel(preferences, ShizukuInstallCheck { true }, novelFonts = FakeNovelFonts(book)) {
                listOf(SettingsLibraryCategory(id = 1, name = "Reading"))
            }

        viewModel.onEvent(SettingsEvent.SearchOpened)

        val state = viewModel.state.value

        assertTrue(state.isSearchOpen)
        assertEquals(listOf(book), state.novel.importedFonts)
        assertEquals(listOf("Reading"), state.library.categories.map { it.name })
    }

    @Test
    fun `a refused file keeps the font and says why`() {
        val viewModel = viewModel(FakeNovelFonts())

        preferences.novelFont().set("serif")
        viewModel.onEvent(SettingsEvent.NovelFontFileChosen("content://docs/notes.txt"))

        assertEquals("serif", preferences.novelFont().get())
        assertEquals(SettingsNovelFontStatus.UNSUPPORTED_TYPE, viewModel.state.value.novel.fontStatus)

        viewModel.onEvent(SettingsEvent.NovelFontFileChosen("content://docs/throws"))

        assertEquals(SettingsNovelFontStatus.UNREADABLE, viewModel.state.value.novel.fontStatus)
    }

    @Test
    fun `deleting the font in use goes back to the default and another one keeps it`() {
        val book = SettingsNovelFont(name = "Book.ttf", label = "Book")
        val zebra = SettingsNovelFont(name = "Zebra.ttf", label = "Zebra")
        val viewModel = viewModel(FakeNovelFonts(book, zebra))

        preferences.novelFont().set(book.preferenceValue)
        viewModel.onEvent(SettingsEvent.NovelFontsRequested)
        viewModel.onEvent(SettingsEvent.NovelFontDeleteRequested(zebra.name))

        assertEquals(book.preferenceValue, preferences.novelFont().get())
        assertEquals(listOf(book), viewModel.state.value.novel.importedFonts)

        viewModel.onEvent(SettingsEvent.NovelFontDeleteRequested(book.name))

        assertEquals("default", preferences.novelFont().get())
        assertEquals("default", viewModel.state.value.novel.font)
        assertTrue(
            viewModel.state.value.novel.importedFonts
                .isEmpty(),
        )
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

    private fun viewModel(fonts: SettingsNovelFonts = SettingsNovelFonts.None) =
        SettingsViewModel(preferences, ShizukuInstallCheck { true }, novelFonts = fonts)
}
