package eu.kanade.tachiyomi.ui.setting

import android.app.Activity
import android.content.Intent
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.core.content.getSystemService
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.bluelinelabs.conductor.ControllerChangeHandler
import com.bluelinelabs.conductor.ControllerChangeType
import com.google.android.material.tabs.TabLayout
import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.preference.PreferenceValues
import eu.kanade.tachiyomi.data.preference.asImmediateFlow
import eu.kanade.tachiyomi.data.preference.asImmediateFlowIn
import eu.kanade.tachiyomi.ui.base.SmallToolbarInterface
import eu.kanade.tachiyomi.ui.base.controller.DialogController
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.main.TabbedInterface
import eu.kanade.tachiyomi.ui.reader.gpu.CubeLut
import eu.kanade.tachiyomi.ui.reader.gpu.ReaderGpuEffects
import eu.kanade.tachiyomi.ui.reader.novel.NovelAutoScroll
import eu.kanade.tachiyomi.ui.reader.novel.NovelColorDialog
import eu.kanade.tachiyomi.ui.reader.novel.NovelFonts
import eu.kanade.tachiyomi.ui.reader.novel.NovelReaderTheme
import eu.kanade.tachiyomi.ui.reader.settings.FlashColor
import eu.kanade.tachiyomi.ui.reader.settings.OrientationType
import eu.kanade.tachiyomi.ui.reader.settings.PageLayout
import eu.kanade.tachiyomi.ui.reader.settings.ReaderBackgroundColor
import eu.kanade.tachiyomi.ui.reader.settings.ReaderBottomButton
import eu.kanade.tachiyomi.ui.reader.settings.ReadingModeType
import eu.kanade.tachiyomi.ui.reader.viewer.ViewerNavigation
import eu.kanade.tachiyomi.util.lang.addBetaTag
import eu.kanade.tachiyomi.util.system.isTablet
import eu.kanade.tachiyomi.util.system.launchIO
import eu.kanade.tachiyomi.util.system.toast
import eu.kanade.tachiyomi.util.system.withUIContext
import eu.kanade.tachiyomi.util.view.activityBinding
import eu.kanade.tachiyomi.util.view.isControllerVisible
import eu.kanade.tachiyomi.widget.preference.ListMatPreference
import kotlinx.coroutines.flow.launchIn
import java.util.Locale
import eu.kanade.tachiyomi.data.preference.PreferenceKeys as Keys

class SettingsReaderController :
    SettingsController(),
    TabbedInterface {
    // 8SIX: the screen has a Manga and a Novel tab; each shows its own groups
    private var novelTab = false
    private val mangaGroups = mutableListOf<Preference>()
    private val novelGroups = mutableListOf<Preference>()

    override fun setupPreferenceScreen(screen: PreferenceScreen) =
        screen.apply {
            titleRes = R.string.reader

            preferenceCategory {
                titleRes = R.string.general
                intListPreference(activity) {
                    key = Keys.defaultReadingMode
                    titleRes = R.string.default_reading_mode
                    entriesRes =
                        ReadingModeType.entries
                            .drop(1)
                            .map { value -> value.stringRes }
                            .toTypedArray()
                    entryValues =
                        ReadingModeType.entries
                            .drop(1)
                            .map { value -> value.flagValue }
                    defaultValue = 2
                }
                intListPreference(activity) {
                    key = Keys.doubleTapAnimationSpeed
                    titleRes = R.string.double_tap_anim_speed
                    entries =
                        listOf(
                            context.getString(R.string.no_animation),
                            context.getString(
                                R.string.fast,
                            ),
                            context.getString(R.string.normal),
                        )
                    entryValues = listOf(1, 250, 500) // using a value of 0 breaks the image viewer, so
                    // min is 1
                    defaultValue = 500
                }
                switchPreference {
                    key = Keys.enableTransitions
                    titleRes = R.string.animate_page_transitions
                    defaultValue = true
                }
                multiSelectListPreferenceMat(activity) {
                    key = Keys.readerBottomButtons
                    titleRes = R.string.display_buttons_bottom_reader
                    val enumConstants = ReaderBottomButton.entries
                    entriesRes = ReaderBottomButton.entries.map { it.stringRes }.toTypedArray()
                    entryValues = enumConstants.map { it.value }
                    allSelectionRes = R.string.display_options
                    allIsAlwaysSelected = true
                    showAllLast = true
                    val defaults = ReaderBottomButton.BUTTONS_DEFAULTS.toMutableList()
                    if (context.isTablet()) {
                        defaults.add(ReaderBottomButton.ShiftDoublePage.value)
                    }
                    defaultValue = defaults
                }
                infoPreference(R.string.certain_buttons_can_be_found)
            }

            preferenceCategory {
                titleRes = R.string.display

                intListPreference(activity) {
                    key = Keys.defaultOrientationType
                    titleRes = R.string.default_orientation
                    val enumConstants = OrientationType.entries.drop(1)
                    entriesRes = enumConstants.map { it.stringRes }.toTypedArray()
                    entryValues = enumConstants.map { value -> value.flagValue }
                    defaultValue = OrientationType.FREE.flagValue
                }
                intListPreference(activity) {
                    key = Keys.readerTheme
                    titleRes = R.string.background_color
                    val enumConstants = ReaderBackgroundColor.entries
                    entriesRes = enumConstants.map { it.longStringRes ?: it.stringRes }.toTypedArray()
                    entryValues = enumConstants.map { it.prefValue }
                    defaultValue = ReaderBackgroundColor.SMART_PAGE.prefValue
                }
                switchPreference {
                    key = Keys.fullscreen
                    titleRes = R.string.fullscreen
                    defaultValue = true
                }
                switchPreference {
                    key = Keys.keepScreenOn
                    titleRes = R.string.keep_screen_on
                    defaultValue = true
                }
                // 8SIX -->
                switchPreference {
                    key = Keys.readerHdr
                    titleRes = R.string.reader_hdr_pages
                    summaryRes = R.string.reader_hdr_pages_summary
                    defaultValue = true
                    isVisible = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE
                }
                // GPU page shaders: a .cube color LUT, turned on in the reader's filter settings
                preference {
                    key = "reader_lut_file"
                    titleRes = R.string.reader_color_lut_file
                    isVisible = ReaderGpuEffects.isSupported
                    preferences.readerLutName().asImmediateFlowIn(viewScope) { name ->
                        summary = name.ifBlank { context.getString(R.string.reader_color_lut_none) }
                    }
                    onClick {
                        val intent =
                            Intent(Intent.ACTION_OPEN_DOCUMENT)
                                .addCategory(Intent.CATEGORY_OPENABLE)
                                .setType("*/*")
                        runCatching { startActivityForResult(intent, CODE_LUT_FILE) }
                    }
                }
                // 8SIX <--
                switchPreference {
                    key = Keys.showPageNumber
                    titleRes = R.string.show_page_number
                    defaultValue = true
                }
                intListPreference(activity) {
                    bindTo(preferences.landscapeCutoutBehavior())
                    title = "${context.getString(R.string.cutout_area_behavior)} (${context.getString(R.string.landscape)})"
                    entriesRes =
                        arrayOf(
                            R.string.pad_cutout_areas,
                            R.string.ignore_cutout_areas,
                        )
                    entryRange = 0..1
                    defaultValue = 0
                    isVisible =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            activity
                                ?.getSystemService<DisplayManager>()
                                ?.getDisplay(Display.DEFAULT_DISPLAY)
                                ?.cutout != null
                        } else {
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                        }
                }
            }

            preferenceCategory {
                titleRes = R.string.e_ink

                switchPreference {
                    bindTo(preferences.flashOnPageChange())
                    titleRes = R.string.flash_page_on_change
                    summaryRes = R.string.flash_page_on_change_summary
                }
                sliderPreference {
                    bindTo(preferences.flashDurationMillis())
                    titleRes = R.string.flash_duration
                    entryValues = (100..1500 step 100).toList()
                    valueFormatter = { "${it}ms" }
                    visibleIf(preferences.flashOnPageChange()) { it }
                }
                sliderPreference {
                    bindTo(preferences.flashPageInterval())
                    titleRes = R.string.flash_page_interval
                    entryValues = (1..10).toList()
                    valueFormatter = { context.resources.getQuantityString(R.plurals.pages_plural, it, it) }
                    visibleIf(preferences.flashOnPageChange()) { it }
                }
                listPreference(activity) {
                    bindTo(preferences.flashColor())
                    titleRes = R.string.flash_with
                    entriesRes =
                        arrayOf(
                            R.string.flash_black,
                            R.string.flash_white,
                            R.string.flash_white_then_black,
                        )
                    entryValues =
                        listOf(
                            FlashColor.BLACK.name,
                            FlashColor.WHITE.name,
                            FlashColor.WHITE_BLACK.name,
                        )
                    visibleIf(preferences.flashOnPageChange()) { it }
                }
            }

            preferenceCategory {
                titleRes = R.string.reading

                switchPreference {
                    key = Keys.skipRead
                    titleRes = R.string.skip_read_chapters
                    defaultValue = false
                }
                switchPreference {
                    key = Keys.skipFiltered
                    titleRes = R.string.skip_filtered_chapters
                    defaultValue = true
                }
                switchPreference {
                    bindTo(preferences.skipDupe())
                    titleRes = R.string.skip_dupe_chapters
                }
                switchPreference {
                    key = Keys.alwaysShowChapterTransition
                    titleRes = R.string.always_show_chapter_transition
                    summaryRes = R.string.if_disabled_transition_will_skip
                    defaultValue = true
                }
            }

            preferenceCategory {
                titleRes = R.string.paged

                intListPreference(activity) {
                    key = Keys.navigationModePager
                    titleRes = R.string.tap_zones
                    entries =
                        context.resources
                            .getStringArray(R.array.reader_nav)
                            .also { values ->
                                entryRange = 0..values.size
                            }.toList()
                    defaultValue = "0"
                }
                listPreference(activity) {
                    key = Keys.pagerNavInverted
                    titleRes = R.string.invert_tapping
                    entriesRes =
                        arrayOf(
                            R.string.none,
                            R.string.horizontally,
                            R.string.vertically,
                            R.string.both_axes,
                        )
                    entryValues =
                        listOf(
                            ViewerNavigation.TappingInvertMode.NONE.name,
                            ViewerNavigation.TappingInvertMode.HORIZONTAL.name,
                            ViewerNavigation.TappingInvertMode.VERTICAL.name,
                            ViewerNavigation.TappingInvertMode.BOTH.name,
                        )
                    defaultValue = ViewerNavigation.TappingInvertMode.NONE.name
                }

                intListPreference(activity) {
                    key = Keys.imageScaleType
                    titleRes = R.string.scale_type
                    entriesRes =
                        arrayOf(
                            R.string.fit_screen,
                            R.string.stretch,
                            R.string.fit_width,
                            R.string.fit_height,
                            R.string.original_size,
                            R.string.smart_fit,
                        )
                    entryRange = 1..6
                    defaultValue = 1
                }

                intListPreference(activity) {
                    key = Keys.pagerCutoutBehavior
                    titleRes = R.string.cutout_area_behavior
                    entriesRes =
                        arrayOf(
                            R.string.pad_cutout_areas,
                            R.string.start_past_cutout,
                            R.string.ignore_cutout_areas,
                        )
                    summaryRes = R.string.cutout_behavior_only_applies
                    entryRange = 0..2
                    defaultValue = 0
                    // Calling this once to show only on cutout
                    isVisible =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            activityBinding
                                ?.root
                                ?.rootWindowInsets
                                ?.displayCutout
                                ?.safeInsetTop != null ||
                                activityBinding
                                    ?.root
                                    ?.rootWindowInsets
                                    ?.displayCutout
                                    ?.safeInsetBottom != null
                        } else {
                            false
                        }
                    // Calling this a second time in case activity is recreated while on this page
                    // Keep the first so it shouldn't animate hiding the preference for phones without
                    // cutouts
                    activityBinding?.root?.post {
                        isVisible =
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                activityBinding
                                    ?.root
                                    ?.rootWindowInsets
                                    ?.displayCutout
                                    ?.safeInsetTop != null ||
                                    activityBinding
                                        ?.root
                                        ?.rootWindowInsets
                                        ?.displayCutout
                                        ?.safeInsetBottom != null
                            } else {
                                false
                            }
                    }
                }
                switchPreference {
                    bindTo(preferences.landscapeZoom())
                    titleRes = R.string.zoom_double_page_spreads
                    visibleIf(preferences.imageScaleType()) { it == 1 }
                }
                intListPreference(activity) {
                    key = Keys.zoomStart
                    titleRes = R.string.zoom_start_position
                    entriesRes =
                        arrayOf(
                            R.string.automatic,
                            R.string.left,
                            R.string.right,
                            R.string.center,
                        )
                    entryRange = 1..4
                    defaultValue = 1
                }
                switchPreference {
                    key = Keys.cropBorders
                    titleRes = R.string.crop_borders
                    defaultValue = false
                }
                switchPreference {
                    bindTo(preferences.navigateToPan())
                    titleRes = R.string.navigate_pan
                }
                intListPreference(activity) {
                    key = Keys.pageLayout
                    title = context.getString(R.string.page_layout).addBetaTag(context)
                    dialogTitleRes = R.string.page_layout
                    val enumConstants = PageLayout.entries
                    entriesRes = enumConstants.map { it.fullStringRes }.toTypedArray()
                    entryValues = enumConstants.map { it.value }
                    defaultValue = PageLayout.AUTOMATIC.value
                }
                infoPreference(R.string.automatic_can_still_switch).apply {
                    preferences.pageLayout().asImmediateFlowIn(viewScope) { isVisible = it == PageLayout.AUTOMATIC.value }
                }
                switchPreference {
                    key = Keys.automaticSplitsPage
                    titleRes = R.string.split_double_pages_portrait
                    defaultValue = false
                    preferences.pageLayout().asImmediateFlowIn(viewScope) { isVisible = it == PageLayout.AUTOMATIC.value }
                }
                switchPreference {
                    key = Keys.invertDoublePages
                    titleRes = R.string.invert_double_pages
                    defaultValue = false
                    preferences.pageLayout().asImmediateFlowIn(viewScope) { isVisible = it != PageLayout.SINGLE_PAGE.value }
                }
            }
            preferenceCategory {
                titleRes = R.string.long_strip

                intListPreference(activity) {
                    key = Keys.navigationModeWebtoon
                    titleRes = R.string.tap_zones
                    entries =
                        context.resources
                            .getStringArray(R.array.reader_nav)
                            .also { values ->
                                entryRange = 0..values.size
                            }.toList()
                    defaultValue = "0"
                }
                listPreference(activity) {
                    key = Keys.webtoonNavInverted
                    titleRes = R.string.invert_tapping
                    entriesRes =
                        arrayOf(
                            R.string.none,
                            R.string.horizontally,
                            R.string.vertically,
                            R.string.both_axes,
                        )
                    entryValues =
                        listOf(
                            ViewerNavigation.TappingInvertMode.NONE.name,
                            ViewerNavigation.TappingInvertMode.HORIZONTAL.name,
                            ViewerNavigation.TappingInvertMode.VERTICAL.name,
                            ViewerNavigation.TappingInvertMode.BOTH.name,
                        )
                    defaultValue = ViewerNavigation.TappingInvertMode.NONE.name
                }
                listPreference(activity) {
                    bindTo(preferences.webtoonReaderHideThreshold())
                    titleRes = R.string.pref_hide_threshold
                    val enumValues = PreferenceValues.ReaderHideThreshold.entries
                    entriesRes = enumValues.map { it.titleResId }.toTypedArray()
                    entryValues = enumValues.map { it.name }
                }
                switchPreference {
                    key = Keys.cropBordersWebtoon
                    titleRes = R.string.crop_borders
                    defaultValue = false
                }

                sliderPreference {
                    bindTo(preferences.webtoonSidePadding())
                    titleRes = R.string.pref_webtoon_side_padding
                    entryValues = (0..25 step 5).toList()
                    valueFormatter = { if (it == 0) context.getString(R.string.none) else "$it%" }
                }

                intListPreference(activity) {
                    key = Keys.webtoonPageLayout
                    title = context.getString(R.string.page_layout)
                    dialogTitleRes = R.string.page_layout
                    val enumConstants = arrayOf(PageLayout.SINGLE_PAGE, PageLayout.SPLIT_PAGES)
                    entriesRes = enumConstants.map { it.fullStringRes }.toTypedArray()
                    entryValues = enumConstants.map { it.webtoonValue }
                    defaultValue = PageLayout.SINGLE_PAGE.value
                }

                switchPreference {
                    key = Keys.webtoonInvertDoublePages
                    titleRes = R.string.invert_double_pages
                    defaultValue = false
                }

                switchPreference {
                    key = Keys.webtoonEnableZoomOut
                    titleRes = R.string.enable_zoom_out
                    defaultValue = false
                }

                // KMK -->
                sliderPreference {
                    bindTo(preferences.webtoonPageGap())
                    titleRes = R.string.webtoon_page_gap
                    entryValues = (0..32 step 4).toList()
                    valueFormatter = { if (it == 0) context.getString(R.string.none) else "${it}dp" }
                }

                switchPreference {
                    key = Keys.webtoonDisableZoom
                    titleRes = R.string.disable_pinch_zoom
                    defaultValue = false
                }
                // KMK <--
            }
            preferenceCategory {
                titleRes = R.string.navigation

                switchPreference {
                    key = Keys.readWithVolumeKeys
                    titleRes = R.string.volume_keys
                    defaultValue = false
                }
                switchPreference {
                    key = Keys.readWithVolumeKeysInverted
                    titleRes = R.string.invert_volume_keys
                    defaultValue = false

                    preferences.readWithVolumeKeys().asImmediateFlow { isVisible = it }.launchIn(viewScope)
                }
                multiSelectListPreferenceMat(activity) {
                    key = Keys.readerVerticalSeekbarModes
                    titleRes = R.string.vertical_seekbar
                    val modes = ReadingModeType.entries.filter { it != ReadingModeType.DEFAULT }
                    entriesRes = modes.map { it.stringRes }.toTypedArray()
                    entryValues = modes.map { it.prefValue.toString() }
                    defaultValue = preferences.readerVerticalSeekbarModes().defaultValue.toList()
                    noSelectionRes = R.string.none
                }
                sliderPreference {
                    bindTo(preferences.readerVerticalSeekbarHeightPercent())
                    titleRes = R.string.vertical_seekbar_height
                    entryValues = (60..100 step 5).toList()
                    valueFormatter = { "$it%" }
                    preferences.readerVerticalSeekbarModes().asImmediateFlowIn(viewScope) { isVisible = it.isNotEmpty() }
                }
                twoButtonPreference {
                    bindTo(preferences.readerVerticalSeekbarDockLeft())
                    inverted = true
                    forceDirection = true
                    titleRes = R.string.vertical_seekbar_dock_left
                    startTextRes = R.string.left
                    endTextRes = R.string.right
                    preferences.readerVerticalSeekbarModes().asImmediateFlowIn(viewScope) { isVisible = it.isNotEmpty() }
                }
            }

            preferenceCategory {
                titleRes = R.string.downloading

                sliderPreference {
                    bindTo(preferences.preloadSize())
                    titleRes = R.string.page_preload_amount
                    summaryRes = R.string.amount_of_pages_to_preload
                    entryValues = (4..20 step 2).toList()
                    valueFormatter = { context.resources.getQuantityString(R.plurals.pages_plural, it, it) }
                }
            }

            preferenceCategory {
                titleRes = R.string.actions

                switchPreference {
                    key = Keys.readWithLongTap
                    titleRes = R.string.show_on_long_press
                    defaultValue = true
                }
                switchPreference {
                    bindTo(preferences.folderPerManga())
                    titleRes = R.string.save_pages_separately
                    summaryRes = R.string.create_folders_by_manga_title
                }
            }

            // 8SIX -->
            mangaGroups.clear()
            novelGroups.clear()
            for (index in 0 until preferenceCount) mangaGroups += getPreference(index)
            setupNovelPreferences(this)
            for (index in mangaGroups.size until preferenceCount) novelGroups += getPreference(index)
            if (preferenceKey?.startsWith("novel_") == true) novelTab = true
            showTab()
            // 8SIX <--
        }

    // 8SIX -->
    private fun showTab() {
        mangaGroups.forEach { it.isVisible = !novelTab }
        novelGroups.forEach { it.isVisible = novelTab }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(NOVEL_TAB, novelTab)
        super.onSaveInstanceState(outState)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        novelTab = savedInstanceState.getBoolean(NOVEL_TAB)
        showTab()
    }

    override fun onChangeStarted(
        handler: ControllerChangeHandler,
        type: ControllerChangeType,
    ) {
        super.onChangeStarted(handler, type)
        if (type.isEnter) {
            if (isControllerVisible) setupTabs()
        } else {
            val next = router.backstack.lastOrNull()?.controller
            if (next !is DialogController) (activity as? MainActivity)?.showTabBar(show = false, animate = next !is SmallToolbarInterface)
        }
    }

    private fun setupTabs() {
        val tabs = activityBinding?.mainTabs ?: return
        tabs.removeAllTabs()
        tabs.clearOnTabSelectedListeners()
        listOf(R.string.manga, R.string.novel).forEachIndexed { index, title ->
            tabs.addTab(tabs.newTab().setText(title).also { it.view.tooltipText = null }, (index == 1) == novelTab)
        }
        tabs.addOnTabSelectedListener(
            object : TabLayout.OnTabSelectedListener {
                override fun onTabSelected(tab: TabLayout.Tab?) {
                    novelTab = tab?.position == 1
                    showTab()
                    listView.scrollToPosition(0)
                }

                override fun onTabUnselected(tab: TabLayout.Tab?) = Unit

                override fun onTabReselected(tab: TabLayout.Tab?) = listView.smoothScrollToPosition(0)
            },
        )
        (activity as? MainActivity)?.showTabBar(true)
        activityBinding?.appBar?.useTabsInPreLayout = true
        listView.requestApplyInsets()
    }

    private fun setupNovelPreferences(screen: PreferenceScreen) =
        with(screen) {
            preferenceCategory {
                titleRes = R.string.general
                intListPreference(activity) {
                    bindTo(preferences.novelReadingMode())
                    titleRes = R.string.reading_mode
                    entriesRes = arrayOf(R.string.novel_mode_continuous, R.string.novel_mode_chapter, R.string.paged)
                    entryValues = listOf(0, 1, 2)
                }
                switchPreference {
                    bindTo(preferences.novelPageAnimation())
                    titleRes = R.string.animate_page_transitions
                    visibleIf(preferences.novelReadingMode()) { it == 2 }
                }
                switchPreference {
                    bindTo(preferences.novelKeepScreenOn())
                    titleRes = R.string.keep_screen_on
                }
            }

            preferenceCategory {
                titleRes = R.string.novel_theme
                intListPreference(activity) {
                    bindTo(preferences.novelTheme())
                    titleRes = R.string.novel_theme
                    entriesRes = NovelReaderTheme.entries.map { it.stringRes }.toTypedArray()
                    entryValues = NovelReaderTheme.entries.map { it.prefValue }
                }
                preference {
                    key = "novel_custom_background_picker"
                    isPersistent = false
                    titleRes = R.string.background_color
                    visibleIf(preferences.novelTheme()) { it == NovelReaderTheme.CUSTOM.prefValue }
                    preferences.novelCustomBackground().asImmediateFlowIn(viewScope) { summary = NovelReaderTheme.hex(it) }
                    onClick {
                        NovelColorDialog.show(
                            activity ?: return@onClick,
                            R.string.background_color,
                            preferences.novelCustomBackground().get(),
                            NovelReaderTheme.SWATCHES,
                            automatic = false,
                        ) { preferences.novelCustomBackground().set(it) }
                    }
                }
                preference {
                    key = "novel_custom_text_picker"
                    isPersistent = false
                    titleRes = R.string.novel_text_color
                    visibleIf(preferences.novelTheme()) { it == NovelReaderTheme.CUSTOM.prefValue }
                    preferences.novelCustomText().asImmediateFlowIn(viewScope) {
                        summary = if (it == 0) context.getString(R.string.automatic) else NovelReaderTheme.hex(it)
                    }
                    onClick {
                        NovelColorDialog.show(
                            activity ?: return@onClick,
                            R.string.novel_text_color,
                            preferences.novelCustomText().get(),
                            TEXT_SWATCHES,
                            automatic = true,
                        ) { preferences.novelCustomText().set(it) }
                    }
                }
            }

            preferenceCategory {
                titleRes = R.string.novel_text
                listPreference(activity) {
                    bindTo(preferences.novelFont())
                    titleRes = R.string.app_font
                    val fonts = NovelFonts.imported(context)
                    entries =
                        listOf(
                            context.getString(R.string.font_system),
                            context.getString(R.string.font_serif),
                            context.getString(R.string.font_monospace),
                            context.getString(R.string.novel_font_nunito),
                        ) + fonts.map(NovelFonts::displayName)
                    entryValues =
                        listOf(NovelFonts.DEFAULT, NovelFonts.SERIF, NovelFonts.MONOSPACE, NovelFonts.NUNITO) +
                        fonts.map { NovelFonts.FILE_PREFIX + it.name }
                    fontList = this
                }
                preference {
                    key = "novel_import_font"
                    isPersistent = false
                    titleRes = R.string.novel_import_font
                    summaryRes = R.string.novel_font_summary
                    onClick {
                        val intent =
                            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE)
                                type = "*/*"
                            }
                        startActivityForResult(intent, CODE_FONT_FILE)
                    }
                }
                sliderPreference {
                    bindTo(preferences.novelTextSize())
                    titleRes = R.string.novel_text_size
                    entryValues = (12..36).toList()
                }
                sliderPreference {
                    bindTo(preferences.novelLineHeight())
                    titleRes = R.string.novel_line_height
                    entryValues = (10..25).toList()
                    valueFormatter = ::tenths
                }
                sliderPreference {
                    bindTo(preferences.novelLetterSpacing())
                    titleRes = R.string.novel_letter_spacing
                    entryValues = (-5..20).toList()
                    valueFormatter = { String.format(Locale.getDefault(), "%.2f", it / 100f) }
                }
                sliderPreference {
                    bindTo(preferences.novelParagraphSpacing())
                    titleRes = R.string.novel_paragraph_spacing
                    entryValues = (0..20).toList()
                    valueFormatter = ::tenths
                }
                sliderPreference {
                    bindTo(preferences.novelParagraphIndent())
                    titleRes = R.string.novel_paragraph_indent
                    entryValues = (0..40 step 5).toList()
                    valueFormatter = ::tenths
                }
                intListPreference(activity) {
                    bindTo(preferences.novelAlignment())
                    titleRes = R.string.novel_text_alignment
                    entriesRes =
                        arrayOf(R.string.novel_align_start, R.string.novel_align_center, R.string.novel_align_end, R.string.novel_justify)
                    entryValues = (0..3).toList()
                }
                switchPreference {
                    bindTo(preferences.novelHyphenation())
                    titleRes = R.string.novel_hyphenation
                    summaryRes = R.string.novel_hyphenation_summary
                }
                switchPreference {
                    bindTo(preferences.novelBionicReading())
                    titleRes = R.string.novel_bionic_reading
                    summaryRes = R.string.novel_bionic_reading_summary
                }
            }

            preferenceCategory {
                titleRes = R.string.novel_margins
                sliderPreference {
                    bindTo(preferences.novelHorizontalMargin())
                    titleRes = R.string.novel_side_margins
                    entryValues = (0..64 step 4).toList()
                    valueFormatter = { "$it dp" }
                }
                sliderPreference {
                    bindTo(preferences.novelVerticalMargin())
                    titleRes = R.string.novel_vertical_margins
                    entryValues = (0..64 step 4).toList()
                    valueFormatter = { "$it dp" }
                }
            }

            preferenceCategory {
                titleRes = R.string.navigation
                sliderPreference {
                    bindTo(preferences.novelAutoScrollSpeed())
                    titleRes = R.string.novel_auto_scroll_speed
                    entryValues = (NovelAutoScroll.MIN_SPEED..NovelAutoScroll.MAX_SPEED).toList()
                }
                switchPreference {
                    bindTo(preferences.novelVolumeKeys())
                    titleRes = R.string.volume_keys
                }
                switchPreference {
                    bindTo(preferences.novelVolumeKeysInverted())
                    titleRes = R.string.invert_volume_keys
                    visibleIf(preferences.novelVolumeKeys()) { it }
                }
            }
        }

    private var fontList: ListMatPreference? = null

    private fun tenths(value: Int) = String.format(Locale.getDefault(), "%.1f", value / 10f)

    /** Adds an imported font to the font list and selects it. */
    private fun importFont(uri: Uri) {
        val context = applicationContext ?: return
        viewScope.launchIO {
            val name = UniFile.fromUri(context, uri)?.name ?: "font.ttf"
            val result = runCatching { NovelFonts.import(context, uri, name) }
            withUIContext {
                result
                    .onSuccess { choice ->
                        preferences.novelFont().set(choice)
                        fontList?.let { list ->
                            val file = NovelFonts.imported(context).find { NovelFonts.FILE_PREFIX + it.name == choice }
                            if (file != null && choice !in list.entryValues) {
                                list.entries = list.entries + NovelFonts.displayName(file)
                                list.entryValues = list.entryValues + choice
                            }
                        }
                        listView.adapter?.notifyDataSetChanged()
                        context.toast(R.string.novel_font_imported)
                    }.onFailure { context.toast(context.getString(R.string.novel_font_invalid, it.message.orEmpty())) }
            }
        }
    }
    // 8SIX <--

    // 8SIX -->
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
    ) {
        if (resultCode != Activity.RESULT_OK) return
        val uri = data?.data ?: return
        if (requestCode == CODE_FONT_FILE) {
            importFont(uri)
            return
        }
        if (requestCode != CODE_LUT_FILE) return
        val context = applicationContext ?: return
        viewScope.launchIO {
            val result =
                runCatching {
                    val text =
                        context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
                            ?: error("Could not open the file")
                    // Checked before it replaces the current one
                    CubeLut.parse(text)
                    ReaderGpuEffects.lutFile(context).writeText(text)
                    UniFile.fromUri(context, uri)?.name ?: "LUT"
                }
            withUIContext {
                result
                    .onSuccess { name ->
                        preferences.readerLutName().set(name)
                        preferences.readerLutEnabled().set(true)
                        context.toast(R.string.reader_color_lut_loaded)
                    }.onFailure { context.toast(context.getString(R.string.reader_color_lut_invalid, it.message.orEmpty())) }
            }
        }
    }

    private companion object {
        const val CODE_LUT_FILE = 8601
        const val CODE_FONT_FILE = 8602
        const val NOVEL_TAB = "novel_tab"

        /** Text colors offered for a custom theme. */
        val TEXT_SWATCHES =
            intArrayOf(
                0xFF000000.toInt(),
                0xFF1F1F1F.toInt(),
                0xFF3C3C3C.toInt(),
                0xFF5B4636.toInt(),
                0xFF2E3440.toInt(),
                0xFF1A3A2A.toInt(),
                0xFF3B2F5C.toInt(),
                0xFF7A7A7A.toInt(),
                0xFFB0B0B0.toInt(),
                0xFFC4C4C4.toInt(),
                0xFFDDDDDD.toInt(),
                0xFFEFE3C8.toInt(),
                0xFFE8DCC0.toInt(),
                0xFFF5F5F5.toInt(),
                0xFFFFFFFF.toInt(),
            )
    }
    // 8SIX <--
}
