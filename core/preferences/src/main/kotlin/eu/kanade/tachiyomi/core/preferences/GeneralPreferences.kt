@file:Suppress("TooManyFunctions") // One accessor per J2K preference key in this category.

package eu.kanade.tachiyomi.core.preferences

import java.text.DateFormat

@Suppress("ComplexInterface") // J2K groups these preference accessors in one interface.
interface GeneralPreferences {
    fun startingTab(): Preference<Int>

    fun backReturnsToStart(): Preference<Boolean>

    fun hasShownNotifPermission(): Preference<Boolean>

    fun hasDeniedA11FilePermission(): Preference<Boolean>

    /** Stores a [java.text.SimpleDateFormat] pattern; an empty value uses the short system date format. */
    fun dateFormatPreference(): Preference<String>

    fun dateFormat(format: String = dateFormatPreference().get()): DateFormat

    fun appLanguage(): Preference<String>

    fun useBiometrics(): Preference<Boolean>

    fun lockAfter(): Preference<Int>

    fun lastUnlock(): Preference<Long>

    fun secureScreen(): Preference<PreferenceValues.SecureScreenMode>

    fun hideNotificationContent(): Preference<Boolean>

    fun removeArticles(): Preference<Boolean>

    fun showAllCategories(): Preference<Boolean>

    @Suppress("FunctionNameMaxLength") // J2K preference accessor name is part of the parity contract.
    fun showAllCategoriesWhenSearchingSingleCategory(): Preference<Boolean>

    fun hopperGravity(): Preference<Int>

    fun filterOrder(): Preference<String>

    fun hopperLongPressAction(): Preference<Int>

    fun hideHopper(): Preference<Boolean>

    fun autohideHopper(): Preference<Boolean>

    fun groupLibraryBy(): Preference<Int>

    fun showCategoryInTitle(): Preference<Boolean>

    fun onlySearchPinned(): Preference<Boolean>

    fun onlySearchWithResults(): Preference<Boolean>

    fun hideInLibraryItems(): Preference<Boolean>

    fun showDuplicateInLibraryItems(): Preference<Boolean>

    fun shownFilterTutorial(): Preference<Boolean>

    fun shownChapterSwipeTutorial(): Preference<Boolean>

    fun shownDownloadQueueTutorial(): Preference<Boolean>

    fun shownLongPressCategoryTutorial(): Preference<Boolean>

    fun shownHopperSwipeTutorial(): Preference<Boolean>

    fun shownDownloadSwipeTutorial(): Preference<Boolean>

    fun hideBottomNavOnScroll(): Preference<Boolean>

    fun sideNavIconAlignment(): Preference<Int>

    fun sideNavExpanded(): Preference<Boolean>

    fun showNsfwSources(): Preference<Boolean>

    fun themeMangaDetails(): Preference<Boolean>

    fun renderDescriptionImages(): Preference<Boolean>

    fun showChapterMissingWarnings(): Preference<Boolean>

    fun useLargeToolbar(): Preference<Boolean>

    fun mangaSuggestions(): Preference<Int>

    fun uiDensity(): Preference<Int>

    fun cornerStyle(): Preference<Int>

    fun colorContrast(): Preference<Int>

    fun appFont(): Preference<Int>

    fun reduceMotion(): Preference<Boolean>

    /** Percent of the normal speed of component animations. */
    fun animationSpeed(): Preference<Int>

    /** Percent of the system's display density, applied to this app only. */
    fun displayScale(): Preference<Int>

    fun floatingNavBar(): Preference<Boolean>

    fun paletteStyle(): Preference<Int>

    fun colorSpec(): Preference<Int>

    fun settingsIcons(): Preference<Boolean>

    fun navLabels(): Preference<Int>

    fun mangaSuggestionsSource(): Preference<Int>

    fun mangaRelations(): Preference<Boolean>

    fun precacheCoverChoices(): Preference<Int>

    fun showHiddenChapters(): Preference<Boolean>

    /** Where the read button floats over the chapters: 0 start, 1 center, 2 end. */
    fun readButtonSide(): Preference<Int>

    fun webhookEnabled(): Preference<Boolean>

    fun webhookUrl(): Preference<String>

    fun showSeriesInShortcuts(): Preference<Boolean>

    fun showSourcesInShortcuts(): Preference<Boolean>

    fun openChapterInShortcuts(): Preference<Boolean>

    fun incognitoMode(): Preference<Boolean>

    fun incognitoExtensions(): Preference<Set<String>>

    fun hasPromptedBeforeUpdateAll(): Preference<Boolean>

    fun sideNavMode(): Preference<Int>

    fun useStaggeredGrid(): Preference<Boolean>
}
