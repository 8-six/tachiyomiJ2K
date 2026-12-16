@file:Suppress("TooManyFunctions") // One accessor per J2K preference key in this category.

package eu.kanade.tachiyomi.core.preferences

@Suppress("ComplexInterface") // J2K groups these preference accessors in one interface.
interface RecentsPreferences {
    fun recentsViewType(): Preference<Int>

    fun showRecentsDownloads(): Preference<ShowRecentsDls>

    fun showRecentsRemHistory(): Preference<Boolean>

    fun showReadInAllRecents(): Preference<Boolean>

    fun showUpdatedTime(): Preference<Boolean>

    fun sortFetchedTime(): Preference<Boolean>

    fun collapseGroupedUpdates(): Preference<Boolean>

    fun groupChaptersHistory(): Preference<GroupType>

    fun collapseGroupedHistory(): Preference<Boolean>

    fun showTitleFirstInRecents(): Preference<Boolean>

    fun lastExtCheck(): Preference<Long>

    fun lastAppCheck(): Preference<Long>

    fun checkForNightly(): Preference<Boolean>

    /**
     * J2K sets `BuildConfig.BETA` in its beta build type; Tachi has no beta build type, so the
     * default is `false` (see D-71).
     */
    fun checkForBetas(): Preference<Boolean>

    fun appShouldAutoUpdate(): Preference<Int>

    fun autoUpdateExtensions(): Preference<Int>

    fun extensionInstaller(): Preference<Int>

    /** J2K removed the getter but kept the `use_shizuku` constant; Tachi keeps both with default `false`. */
    fun useShizukuForExtensions(): Preference<Boolean>
}
