package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences

// novel_alignment's position of justified text, which the old novel_justify flag also records.
private const val ALIGNMENT_JUSTIFY = 3

/** The `novel_*` preferences of the Novel tab; the novel reader reads them and its sheet writes the same keys. */
internal class SettingsNovelBindings(
    preferences: Preferences,
) {
    private val toggles: Map<SettingsNovelToggle, Preference<Boolean>> =
        with(preferences) {
            mapOf(
                SettingsNovelToggle.PAGE_ANIMATION to novelPageAnimation(),
                SettingsNovelToggle.KEEP_SCREEN_ON to novelKeepScreenOn(),
                SettingsNovelToggle.HYPHENATION to novelHyphenation(),
                SettingsNovelToggle.BIONIC_READING to novelBionicReading(),
                SettingsNovelToggle.VOLUME_KEYS to novelVolumeKeys(),
                SettingsNovelToggle.INVERT_VOLUME_KEYS to novelVolumeKeysInverted(),
            )
        }

    private val numbers: Map<SettingsNovelChoice, Preference<Int>> =
        with(preferences) {
            mapOf(
                SettingsNovelChoice.READING_MODE to novelReadingMode(),
                SettingsNovelChoice.THEME to novelTheme(),
                SettingsNovelChoice.TEXT_SIZE to novelTextSize(),
                SettingsNovelChoice.LINE_HEIGHT to novelLineHeight(),
                SettingsNovelChoice.LETTER_SPACING to novelLetterSpacing(),
                SettingsNovelChoice.ALIGNMENT to novelAlignment(),
                SettingsNovelChoice.PARAGRAPH_SPACING to novelParagraphSpacing(),
                SettingsNovelChoice.PARAGRAPH_INDENT to novelParagraphIndent(),
                SettingsNovelChoice.HORIZONTAL_MARGIN to novelHorizontalMargin(),
                SettingsNovelChoice.VERTICAL_MARGIN to novelVerticalMargin(),
                SettingsNovelChoice.AUTO_SCROLL_SPEED to novelAutoScrollSpeed(),
            )
        }

    private val colors: Map<SettingsNovelColor, Preference<Int>> =
        mapOf(
            SettingsNovelColor.BACKGROUND to preferences.novelCustomBackground(),
            SettingsNovelColor.TEXT to preferences.novelCustomText(),
        )

    private val font = preferences.novelFont()
    private val justify = preferences.novelJustify()

    val bound: List<Preference<*>> = toggles.values + numbers.values + colors.values + listOf(font)

    /**
     * Older builds kept only novel_justify, which still sets the alignment's default, so the alignment row counts as
     * changed when either key is and restores both, as the reader writes both.
     */
    val linked: Map<String, Preference<*>> = mapOf(SettingsNovelItems.alignment.key to justify)

    fun load(): SettingsNovelState =
        SettingsNovelState(
            toggles = toggles.mapValues { (_, preference) -> preference.get() },
            choices = SettingsNovelChoice.entries.associateWith { choice -> numbers.getValue(choice).get() },
            colors = colors.mapValues { (_, preference) -> preference.get() },
            font = font.get(),
        )

    fun persist(event: SettingsEvent.NovelReader) {
        when (event) {
            is SettingsEvent.NovelToggleChanged -> toggles.getValue(event.toggle).set(event.isEnabled)
            is SettingsEvent.NovelChoiceChanged -> write(event.choice, event.value)
            is SettingsEvent.NovelColorChanged -> colors.getValue(event.color).set(event.value)
            is SettingsEvent.NovelFontChanged -> font.set(event.name)
            is SettingsEvent.NovelFontImported -> event.result.font?.let { font.set(it.preferenceValue) }
            is SettingsEvent.NovelFontDeleted -> forgetFont(event.name)
            is SettingsEvent.NovelFontsLoaded -> Unit
        }
    }

    // As in J2K, only a deleted font that is in use changes the preference.
    private fun forgetFont(name: String) {
        if (font.get() == NOVEL_FONT_FILE_PREFIX + name) font.delete()
    }

    private fun write(
        choice: SettingsNovelChoice,
        value: Int,
    ) {
        numbers.getValue(choice).set(value)

        if (choice == SettingsNovelChoice.ALIGNMENT) {
            justify.set(value == ALIGNMENT_JUSTIFY)
        }
    }
}
