package eu.kanade.tachiyomi.feature.settings.state

import android.os.Build
import eu.kanade.tachiyomi.core.preferences.FlashColor
import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.preferences.TappingInvertMode

/** The preferences of the Reader page. The reader reads them as the defaults of entries without their own. */
internal class SettingsReaderBindings(
    preferences: Preferences,
) {
    private val toggles: Map<SettingsReaderToggle, Preference<Boolean>> =
        with(preferences) {
            mapOf(
                SettingsReaderToggle.PAGE_TRANSITIONS to pageTransitions(),
                SettingsReaderToggle.FULLSCREEN to fullscreen(),
                SettingsReaderToggle.KEEP_SCREEN_ON to keepScreenOn(),
                SettingsReaderToggle.HDR to readerHdr(),
                SettingsReaderToggle.SHOW_PAGE_NUMBER to showPageNumber(),
                SettingsReaderToggle.FLASH to flashOnPageChange(),
                SettingsReaderToggle.SKIP_READ to skipRead(),
                SettingsReaderToggle.SKIP_FILTERED to skipFiltered(),
                SettingsReaderToggle.SKIP_DUPE to skipDupe(),
                SettingsReaderToggle.ALWAYS_SHOW_CHAPTER_TRANSITION to alwaysShowChapterTransition(),
                SettingsReaderToggle.PAGER_CROP_BORDERS to cropBorders(),
                SettingsReaderToggle.LANDSCAPE_ZOOM to landscapeZoom(),
                SettingsReaderToggle.NAVIGATE_TO_PAN to navigateToPan(),
                SettingsReaderToggle.AUTOMATIC_SPLITS to automaticSplitsPage(),
                SettingsReaderToggle.INVERT_DOUBLE_PAGES to invertDoublePages(),
                SettingsReaderToggle.WEBTOON_CROP_BORDERS to cropBordersWebtoon(),
                SettingsReaderToggle.WEBTOON_INVERT_DOUBLE_PAGES to webtoonInvertDoublePages(),
                SettingsReaderToggle.ZOOM_OUT to webtoonEnableZoomOut(),
                SettingsReaderToggle.DISABLE_ZOOM to webtoonDisableZoom(),
                SettingsReaderToggle.VOLUME_KEYS to readWithVolumeKeys(),
                SettingsReaderToggle.INVERT_VOLUME_KEYS to readWithVolumeKeysInverted(),
                SettingsReaderToggle.LONG_TAP to readWithLongTap(),
                SettingsReaderToggle.SAVE_PAGES_SEPARATELY to folderPerManga(),
            )
        }

    // The rows that store an enum are in [enums] instead, read and written through their ordinal.
    private val numbers: Map<SettingsReaderChoice, Preference<Int>> =
        with(preferences) {
            mapOf(
                SettingsReaderChoice.READING_MODE to defaultReadingMode(),
                SettingsReaderChoice.DOUBLE_TAP_SPEED to doubleTapAnimSpeed(),
                SettingsReaderChoice.ORIENTATION to defaultOrientationType(),
                SettingsReaderChoice.BACKGROUND to readerTheme(),
                SettingsReaderChoice.LANDSCAPE_CUTOUT to landscapeCutoutBehavior(),
                SettingsReaderChoice.FLASH_DURATION to flashDurationMillis(),
                SettingsReaderChoice.FLASH_INTERVAL to flashPageInterval(),
                SettingsReaderChoice.AUTO_SCROLL_SPEED to autoScrollSpeed(),
                SettingsReaderChoice.AUTO_FLIP_INTERVAL to autoFlipInterval(),
                SettingsReaderChoice.AUTOMATION_DURATION to automationDuration(),
                SettingsReaderChoice.PAGER_TAP_ZONES to navigationModePager(),
                SettingsReaderChoice.SCALE_TYPE to imageScaleType(),
                SettingsReaderChoice.PAGER_CUTOUT to pagerCutoutBehavior(),
                SettingsReaderChoice.ZOOM_START to zoomStart(),
                SettingsReaderChoice.PAGE_LAYOUT to pageLayout(),
                SettingsReaderChoice.WEBTOON_TAP_ZONES to navigationModeWebtoon(),
                SettingsReaderChoice.SIDE_PADDING to webtoonSidePadding(),
                SettingsReaderChoice.WEBTOON_PAGE_LAYOUT to webtoonPageLayout(),
                SettingsReaderChoice.PAGE_GAP to webtoonPageGap(),
                SettingsReaderChoice.VERTICAL_SEEKBAR_HEIGHT to readerVerticalSeekbarHeightPercent(),
                SettingsReaderChoice.PRELOAD to preloadSize(),
            )
        }

    private val sets: Map<SettingsReaderSet, Preference<Set<String>>> =
        mapOf(
            SettingsReaderSet.BOTTOM_BUTTONS to preferences.readerBottomButtons(),
            SettingsReaderSet.VERTICAL_SEEKBAR_MODES to preferences.readerVerticalSeekbarModes(),
        )

    // The side row stores J2K's boolean: 1 is the left.
    private val dockLeft = preferences.readerVerticalSeekbarDockLeft()
    private val lutName = preferences.readerLutName()
    private val lutEnabled = preferences.readerLutEnabled()

    private val pagerInvert = preferences.pagerNavInverted()
    private val webtoonInvert = preferences.webtoonNavInverted()
    private val flashColor = preferences.flashColor()
    private val hideThreshold = preferences.webtoonReaderHideThreshold()

    private val enums: Map<SettingsReaderChoice, Preference<out Enum<*>>> =
        mapOf(
            SettingsReaderChoice.PAGER_INVERT_TAPS to pagerInvert,
            SettingsReaderChoice.WEBTOON_INVERT_TAPS to webtoonInvert,
            SettingsReaderChoice.FLASH_COLOR to flashColor,
            SettingsReaderChoice.HIDE_THRESHOLD to hideThreshold,
        )

    private val enumWriters: Map<SettingsReaderChoice, (Int) -> Unit> =
        mapOf(
            SettingsReaderChoice.PAGER_INVERT_TAPS to { ordinal ->
                pagerInvert.set(TappingInvertMode.entries[ordinal])
            },
            SettingsReaderChoice.WEBTOON_INVERT_TAPS to { ordinal ->
                webtoonInvert.set(TappingInvertMode.entries[ordinal])
            },
            SettingsReaderChoice.FLASH_COLOR to { ordinal -> flashColor.set(FlashColor.entries[ordinal]) },
            SettingsReaderChoice.HIDE_THRESHOLD to { ordinal ->
                hideThreshold.set(PreferenceValues.ReaderHideThreshold.entries[ordinal])
            },
        )

    val bound: List<Preference<*>> = toggles.values + numbers.values + enums.values + sets.values + dockLeft

    /** Not restored from the page, but read again when the reader sheet picks another LUT. */
    val watched: List<Preference<*>> = listOf(lutName)

    fun load(): SettingsReaderState =
        SettingsReaderState(
            toggles = toggles.mapValues { (_, preference) -> preference.get() },
            choices = SettingsReaderChoice.entries.associateWith { choice -> read(choice) },
            sets = sets.mapValues { (_, preference) -> preference.get() },
            lutName = lutName.get(),
            isHdrAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            isLutAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
        )

    fun persist(event: SettingsEvent.Reader) {
        when (event) {
            is SettingsEvent.ReaderToggleChanged -> {
                toggles.getValue(event.toggle).set(event.isEnabled)
            }

            is SettingsEvent.ReaderChoiceChanged -> {
                write(event.choice, event.value)
            }

            is SettingsEvent.ReaderSetChanged -> {
                sets.getValue(event.set).set(event.values)
            }

            // As J2K's page does, a newly loaded LUT is also turned on.
            is SettingsEvent.ReaderLutImported -> {
                event.name?.let { name ->
                    lutName.set(name)
                    lutEnabled.set(true)
                }
            }

            // The view model imports the file; its result is the event that writes.
            is SettingsEvent.ReaderLutFileChosen -> {}
        }
    }

    private fun read(choice: SettingsReaderChoice): Int =
        if (choice == SettingsReaderChoice.VERTICAL_SEEKBAR_SIDE) {
            if (dockLeft.get()) 1 else 0
        } else {
            numbers[choice]?.get() ?: enums.getValue(choice).get().ordinal
        }

    private fun write(
        choice: SettingsReaderChoice,
        value: Int,
    ) {
        val number = numbers[choice]

        if (choice == SettingsReaderChoice.VERTICAL_SEEKBAR_SIDE) {
            dockLeft.set(value == 1)
        } else if (number != null) {
            number.set(value)
        } else {
            enumWriters.getValue(choice)(value)
        }
    }
}
