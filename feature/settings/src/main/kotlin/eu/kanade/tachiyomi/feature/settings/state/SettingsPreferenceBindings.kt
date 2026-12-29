package eu.kanade.tachiyomi.feature.settings.state

import android.os.Build
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeColorSpec
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.ThemePaletteStyle
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart

/** Reads and writes the preferences behind the settings pages, and finds and restores the changed ones. */
@Suppress("TooManyFunctions") // The bindings and helpers for every settings page live here.
internal class SettingsPreferenceBindings(
    private val preferences: Preferences,
) {
    private val library = SettingsLibraryBindings(preferences)
    private val recents = SettingsRecentsBindings(preferences)
    private val reader = SettingsReaderBindings(preferences)
    private val novel = SettingsNovelBindings(preferences)
    private val downloads = SettingsDownloadBindings(preferences)
    private val browse = SettingsBrowseBindings(preferences)
    private val backup = SettingsBackupBindings(preferences)
    private val security = SettingsSecurityBindings(preferences)
    private val appUpdate = SettingsAppUpdateBindings(preferences)

    // Keys that another preference is restored and marked with.
    private val linked: Map<String, Preference<*>> =
        library.linked + novel.linked + downloads.linked + (preferences.lightTheme().key() to preferences.darkTheme())

    private val byKey: Map<String, Preference<*>> =
        with(preferences) {
            listOf(
                startingTab(),
                backReturnsToStart(),
                appLanguage(),
                dateFormatPreference(),
                showSeriesInShortcuts(),
                showSourcesInShortcuts(),
                openChapterInShortcuts(),
                hideNotificationContent(),
                novelsTab(),
                hideBottomNavOnScroll(),
                navLabels(),
                sideNavMode(),
                sideNavIconAlignment(),
                sideNavExpanded(),
                lightTheme(),
                nightMode(),
                themeDarkAmoled(),
                colorContrast(),
                cornerStyle(),
                appFont(),
                uiDensity(),
                reduceMotion(),
                animationSpeed(),
                displayScale(),
                floatingNavBar(),
                paletteStyle(),
                colorSpec(),
                useLargeToolbar(),
                settingsIcons(),
                themeMangaDetails(),
                renderDescriptionImages(),
                showChapterMissingWarnings(),
                extensionInstaller(),
            ).plus(
                library.bound + recents.bound + reader.bound + novel.bound + downloads.bound + browse.bound +
                    backup.bound +
                    security.bound + appUpdate.bound,
            ).associateBy { preference -> preference.key() }
        }

    val keys: Set<String>
        get() = byKey.keys

    /**
     * Once when collected, then whenever a bound preference changes, also from another settings page or another screen.
     * Each preference replays its value to a new collector, which would read every setting once per preference.
     */
    fun changes(): Flow<Unit> =
        (byKey.values + linked.values + downloads.watched + backup.watched + browse.watched + reader.watched)
            .map { preference -> preference.changes().drop(1).map {} }
            .merge()
            .onStart { emit(Unit) }

    fun load(): SettingsUiState =
        with(preferences) {
            SettingsUiState(
                startingTab = startingTab().get(),
                isBackToStart = backReturnsToStart().get(),
                appLanguage = AppLanguage.fromStored(appLanguage().get()),
                dateFormat = dateFormatPreference().get(),
                isSeriesInShortcuts = showSeriesInShortcuts().get(),
                isSourcesInShortcuts = showSourcesInShortcuts().get(),
                isChapterOpenedFromShortcuts = openChapterInShortcuts().get(),
                isNotificationContentHidden = hideNotificationContent().get(),
                novelsTab = novelsTab().get(),
                isBottomNavAutoHideEnabled = hideBottomNavOnScroll().get(),
                navLabels = navLabels().get(),
                sideNavMode = PreferenceValues.SideNavMode.fromValue(sideNavMode().get()),
                sideNavIconAlignment = sideNavIconAlignment().get(),
                isSideNavExpanded = sideNavExpanded().get(),
                lightTheme =
                    Themes.fromStorage(lightTheme().get())
                        ?: Themes.fromStorage(lightTheme().defaultValue())
                        ?: Themes.MONET,
                darkTheme = Themes.resolveDark(stored = darkTheme().get(), fallback = darkTheme().defaultValue()),
                nightMode = ThemeNightMode.fromStored(nightMode().get()),
                isAmoled = themeDarkAmoled().get(),
                contrast = ThemeContrast.fromLevel(colorContrast().get()),
                corners = ThemeCorners.fromLevel(cornerStyle().get()),
                font = ThemeFont.fromLevel(appFont().get()),
                density = ThemeDensity.fromLevel(uiDensity().get()),
                isReduceMotion = reduceMotion().get(),
                animationSpeed = animationSpeed().get(),
                displayScale = displayScale().get(),
                isFloatingNavBar = floatingNavBar().get(),
                paletteStyle = ThemePaletteStyle.fromLevel(paletteStyle().get()),
                colorSpec = ThemeColorSpec.fromLevel(colorSpec().get()),
                isLargeToolbar = useLargeToolbar().get(),
                isSettingsIconsVisible = settingsIcons().get(),
                isMangaDetailsThemed = themeMangaDetails().get(),
                isDescriptionImagesRendered = renderDescriptionImages().get(),
                isChapterMissingWarningShown = showChapterMissingWarnings().get(),
                extensionInstaller = extensionInstaller().get(),
                library = library.load(),
                recents = recents.load(),
                reader = reader.load(),
                novel = novel.load(),
                downloads = downloads.load(),
                backup = backup.load(),
                browse = browse.load(),
                security = security.load(),
                appUpdate = appUpdate.load(),
                isBelowAndroid12 = Build.VERSION.SDK_INT < Build.VERSION_CODES.S,
                isBelowAndroid13 = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU,
                // The light theme defaults to Monet exactly where dynamic color works.
                isDynamicColorAvailable = lightTheme().defaultValue() == Themes.MONET.name,
                dateSampleMillis = System.currentTimeMillis(),
                modifiedKeys = modifiedKeys(),
            )
        }

    /** A value equal to its default is not a change, even when it is stored. */
    fun modifiedKeys(): Set<String> =
        byKey
            .filter { (key, preference) -> preference.isModified() || linked[key]?.isModified() == true }
            .keys

    fun restore(key: String) {
        byKey[key]?.delete()
        linked[key]?.delete()
    }

    fun storedMigrationSources(): String = browse.storedMigrationSources()

    fun pinnedMigrationSources(): String = browse.pinnedMigrationSources()

    fun enabledMigrationSources(sources: List<SettingsCatalogueSource>): String =
        browse.enabledMigrationSources(sources)

    /** Writes what [event] changed, reading the values from [state], the state after the event. */
    @Suppress("CyclomaticComplexMethod") // One line per group of settings.
    fun persist(
        event: SettingsEvent,
        state: SettingsUiState,
    ) {
        when (event) {
            is SettingsEvent.General -> persistGeneral(event)

            is SettingsEvent.Navigation -> persistNavigation(event)

            is SettingsEvent.Appearance -> persistAppearance(event, state)

            is SettingsEvent.DetailsPage -> persistDetailsPage(event)

            is SettingsEvent.Browse -> persistBrowse(event)

            is SettingsEvent.Library -> library.persist(event)

            is SettingsEvent.Recents -> recents.persist(event)

            is SettingsEvent.Reader -> reader.persist(event)

            is SettingsEvent.NovelReader -> novel.persist(event)

            is SettingsEvent.Downloads -> downloads.persist(event)

            is SettingsEvent.Backup -> backup.persist(event)

            is SettingsEvent.Security -> security.persist(event)

            is SettingsEvent.AppUpdate -> appUpdate.persist(event)

            is SettingsEvent.SearchQueryChanged,
            is SettingsEvent.RestoreDefault,
            is SettingsEvent.NovelFontFile,
            SettingsEvent.ManageNotifications,
            SettingsEvent.CategoriesRequested,
            SettingsEvent.EditCategories,
            SettingsEvent.DownloadLocationRequested,
            SettingsEvent.StorageUsageRequested,
            SettingsEvent.DownloadUsageRequested,
            SettingsEvent.ExtensionReposRequested,
            SettingsEvent.FindDuplicatesRequested,
            SettingsEvent.LibraryDisplayRequested,
            SettingsEvent.SourceMigrationRequested,
            SettingsEvent.HistoryClearConfirmed,
            -> Unit
        }
    }

    private fun persistGeneral(event: SettingsEvent.General) {
        when (event) {
            is SettingsEvent.StartingTabChanged -> {
                preferences.startingTab().set(event.value)
            }

            is SettingsEvent.BackToStartChanged -> {
                preferences.backReturnsToStart().set(event.isEnabled)
            }

            is SettingsEvent.AppLanguageChanged -> {
                preferences.appLanguage().set(event.language.tag)
            }

            is SettingsEvent.DateFormatChanged -> {
                preferences.dateFormatPreference().set(event.pattern)
            }

            is SettingsEvent.SeriesShortcutsChanged -> {
                preferences.showSeriesInShortcuts().set(event.isEnabled)
            }

            is SettingsEvent.SourcesShortcutsChanged -> {
                preferences.showSourcesInShortcuts().set(event.isEnabled)
            }

            is SettingsEvent.ChapterShortcutsChanged -> {
                preferences.openChapterInShortcuts().set(event.isEnabled)
            }

            is SettingsEvent.HideNotificationContentChanged -> {
                preferences
                    .hideNotificationContent()
                    .set(event.isEnabled)
            }
        }
    }

    private fun persistNavigation(event: SettingsEvent.Navigation) {
        when (event) {
            is SettingsEvent.NovelsTabChanged -> preferences.novelsTab().set(event.value)
            is SettingsEvent.HideBottomNavOnScrollChanged -> preferences.hideBottomNavOnScroll().set(event.isEnabled)
            is SettingsEvent.SideNavModeChanged -> preferences.sideNavMode().set(event.mode.prefValue)
            is SettingsEvent.SideNavIconAlignmentChanged -> preferences.sideNavIconAlignment().set(event.alignment)
            is SettingsEvent.SideNavExpandedChanged -> preferences.sideNavExpanded().set(event.isExpanded)
            is SettingsEvent.NavLabelsChanged -> preferences.navLabels().set(event.value)
        }
    }

    private fun persistAppearance(
        event: SettingsEvent.Appearance,
        state: SettingsUiState,
    ) {
        when (event) {
            is SettingsEvent.Comfort -> {
                persistComfort(event)
            }

            is SettingsEvent.ThemeChanged -> {
                preferences.lightTheme().set(state.lightTheme.name)
                preferences.darkTheme().set(state.darkTheme.name)
            }

            is SettingsEvent.NightModeChanged -> {
                persistNightMode(event.mode)
            }

            is SettingsEvent.AmoledChanged -> {
                preferences.themeDarkAmoled().set(event.isEnabled)
            }

            is SettingsEvent.ContrastChanged -> {
                preferences.colorContrast().set(event.contrast.ordinal)
            }

            is SettingsEvent.CornersChanged -> {
                preferences.cornerStyle().set(event.corners.ordinal)
            }

            is SettingsEvent.FontChanged -> {
                preferences.appFont().set(event.font.ordinal)
            }

            is SettingsEvent.DensityChanged -> {
                preferences.uiDensity().set(event.density.ordinal)
            }

            is SettingsEvent.ReduceMotionChanged -> {
                preferences.reduceMotion().set(event.isEnabled)
            }

            is SettingsEvent.LargeToolbarChanged -> {
                preferences.useLargeToolbar().set(event.isEnabled)
            }

            is SettingsEvent.SettingsIconsChanged -> {
                preferences.settingsIcons().set(event.isEnabled)
            }
        }
    }

    private fun persistComfort(event: SettingsEvent.Comfort) {
        when (event) {
            is SettingsEvent.AnimationSpeedChanged -> preferences.animationSpeed().set(event.percent)
            is SettingsEvent.DisplayScaleChanged -> preferences.displayScale().set(event.percent)
            is SettingsEvent.FloatingNavBarChanged -> preferences.floatingNavBar().set(event.isEnabled)
            is SettingsEvent.PaletteStyleChanged -> preferences.paletteStyle().set(event.style.ordinal)
            is SettingsEvent.ColorSpecChanged -> preferences.colorSpec().set(event.spec.ordinal)
        }
    }

    // Writing only a real change keeps an untouched night mode unset, so it still follows the default.
    private fun persistNightMode(mode: ThemeNightMode) {
        val stored = ThemeNightMode.toStored(mode)

        if (preferences.nightMode().get() != stored) {
            preferences.nightMode().set(stored)
        }
    }

    private fun persistDetailsPage(event: SettingsEvent.DetailsPage) {
        when (event) {
            is SettingsEvent.MangaDetailsThemeChanged -> {
                preferences.themeMangaDetails().set(event.isEnabled)
            }

            is SettingsEvent.DescriptionImagesChanged -> {
                preferences.renderDescriptionImages().set(event.isEnabled)
            }

            is SettingsEvent.ChapterMissingWarningsChanged -> {
                preferences.showChapterMissingWarnings().set(event.isEnabled)
            }
        }
    }

    private fun persistBrowse(event: SettingsEvent.Browse) {
        when (event) {
            is SettingsEvent.ExtensionInstallerChanged -> preferences.extensionInstaller().set(event.value)

            is SettingsEvent.BrowseRow -> browse.persist(event)

            SettingsEvent.ShizukuMissing,
            SettingsEvent.ShizukuDialogDismissed,
            SettingsEvent.RevokeTrustRequested,
            SettingsEvent.RevokeTrustDismissed,
            SettingsEvent.RevokeTrustConfirmed,
            -> Unit
        }
    }
}

private fun Preference<*>.isModified(): Boolean = get() != defaultValue()
