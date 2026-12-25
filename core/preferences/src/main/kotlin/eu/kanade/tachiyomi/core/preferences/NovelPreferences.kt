@file:Suppress("TooManyFunctions") // One accessor per J2K preference key in this category.

package eu.kanade.tachiyomi.core.preferences

@Suppress("ComplexInterface") // J2K groups these preference accessors in one interface.
interface NovelPreferences {
    fun novelPluginRepos(): Preference<Set<String>>

    fun sourceContentType(): Preference<Int>

    fun novelsTab(): Preference<Int>

    fun recentsContentType(): Preference<Int>

    fun novelGroupLibraryBy(): Preference<Int>

    fun novelLastUsedCategory(): Preference<Int>

    fun novelLastUsedCategoryAtTop(): Preference<Boolean>

    fun novelReadingMode(): Preference<Int>

    fun novelSeriesReadingMode(seriesKey: String): Preference<Int>

    fun novelAlignment(): Preference<Int>

    fun novelFont(): Preference<String>

    fun novelTextSize(): Preference<Int>

    fun novelLineHeight(): Preference<Int>

    fun novelLetterSpacing(): Preference<Int>

    fun novelParagraphSpacing(): Preference<Int>

    fun novelParagraphIndent(): Preference<Int>

    fun novelHorizontalMargin(): Preference<Int>

    fun novelVerticalMargin(): Preference<Int>

    fun novelJustify(): Preference<Boolean>

    fun novelHyphenation(): Preference<Boolean>

    fun novelTheme(): Preference<Int>

    fun novelCustomBackground(): Preference<Int>

    fun novelSavedThemes(): Preference<Set<String>>

    fun novelCustomText(): Preference<Int>

    fun novelVolumeKeys(): Preference<Boolean>

    fun novelVolumeKeysInverted(): Preference<Boolean>

    fun novelKeepScreenOn(): Preference<Boolean>

    /** Not in J2K, whose novel reader has no brightness; apart from the manga reader's. */
    fun novelCustomBrightness(): Preference<Boolean>

    fun novelCustomBrightnessValue(): Preference<Int>

    fun novelPageAnimation(): Preference<Boolean>

    fun novelBionicReading(): Preference<Boolean>

    fun novelAutoScrollSpeed(): Preference<Int>
}
