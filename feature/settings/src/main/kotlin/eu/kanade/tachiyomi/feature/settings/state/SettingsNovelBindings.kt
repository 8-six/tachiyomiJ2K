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

    // The font is stored by name, so it is in [font] instead.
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

    private val font = preferences.novelFont()
    private val justify = preferences.novelJustify()

    val bound: List<Preference<*>> = toggles.values + numbers.values + listOf(font)

    /**
     * Older builds kept only novel_justify, which still sets the alignment's default, so the alignment row counts as
     * changed when either key is and restores both, as the reader writes both.
     */
    val linked: Map<String, Preference<*>> = mapOf(SettingsNovelItems.alignment.key to justify)

    fun load(): SettingsNovelState =
        SettingsNovelState(
            toggles = toggles.mapValues { (_, preference) -> preference.get() },
            choices = SettingsNovelChoice.entries.associateWith { choice -> read(choice) },
        )

    fun persist(event: SettingsEvent.NovelReader) {
        when (event) {
            is SettingsEvent.NovelToggleChanged -> toggles.getValue(event.toggle).set(event.isEnabled)
            is SettingsEvent.NovelChoiceChanged -> write(event.choice, event.value)
        }
    }

    // An unknown name, such as an imported font that is gone, reads as the system font, as in the reader.
    private fun read(choice: SettingsNovelChoice): Int =
        numbers[choice]?.get() ?: NOVEL_FONT_NAMES.indexOf(font.get()).coerceAtLeast(0)

    private fun write(
        choice: SettingsNovelChoice,
        value: Int,
    ) {
        val number = numbers[choice]

        if (number == null) {
            font.set(NOVEL_FONT_NAMES[value])
        } else {
            number.set(value)
        }

        if (choice == SettingsNovelChoice.ALIGNMENT) {
            justify.set(value == ALIGNMENT_JUSTIFY)
        }
    }
}
