package eu.kanade.tachiyomi.feature.settings.screens

import android.content.res.Resources
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsMultiChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsReaderOptionSpec
import eu.kanade.tachiyomi.feature.settings.components.SettingsReaderOptions
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderSet

// OrientationType's flag: its position shifted past the three reading mode bits.
private const val ORIENTATION_SHIFT = 3

private val READING_MODES =
    SettingsReaderOptionSpec(
        values = listOf(1, 2, 3, 4, 5),
        labels =
            listOf(
                R.string.left_to_right_viewer,
                R.string.right_to_left_viewer,
                R.string.vertical_viewer,
                R.string.long_strip,
                R.string.continuous_vertical,
            ),
    )

// 0 breaks the image viewer, so J2K's "no animation" is 1 ms.
private val DOUBLE_TAP_SPEEDS =
    SettingsReaderOptionSpec(
        values = listOf(1, 250, 500),
        labels = listOf(R.string.no_animation, R.string.fast, R.string.normal),
    )

private val ORIENTATIONS =
    SettingsReaderOptionSpec(
        values = listOf(1, 2, 3, 4, 5).map { position -> position shl ORIENTATION_SHIFT },
        labels =
            listOf(
                R.string.free,
                R.string.portrait,
                R.string.landscape,
                R.string.locked_portrait,
                R.string.locked_landscape,
            ),
    )

// ReaderBackgroundColor in J2K's list order, which is not the stored order.
private val BACKGROUNDS =
    SettingsReaderOptionSpec(
        values = listOf(0, 4, 1, 2, 3),
        labels =
            listOf(
                R.string.white,
                R.string.gray_background,
                R.string.black,
                R.string.smart_based_on_page,
                R.string.smart_based_on_page_and_theme,
            ),
    )

private val LANDSCAPE_CUTOUTS = indexed(R.string.pad_cutout_areas, R.string.ignore_cutout_areas)
private val PAGER_CUTOUTS = indexed(R.string.pad_cutout_areas, R.string.start_past_cutout, R.string.ignore_cutout_areas)
private val FLASH_COLORS = indexed(R.string.flash_black, R.string.flash_white, R.string.flash_white_then_black)

// J2K's tap zone list (`reader_nav`), stored as the index.
private val TAP_ZONES =
    indexed(
        R.string.default_value,
        R.string.l_nav,
        R.string.kindlish_nav,
        R.string.edge_nav,
        R.string.right_and_left_nav,
        R.string.disabled,
    )

// TappingInvertMode, stored by name and held here as its ordinal.
private val INVERT_TAPS = indexed(R.string.none, R.string.horizontally, R.string.vertically, R.string.both_axes)

private val SCALE_TYPES =
    SettingsReaderOptionSpec(
        values = listOf(1, 2, 3, 4, 5, 6),
        labels =
            listOf(
                R.string.fit_screen,
                R.string.stretch,
                R.string.fit_width,
                R.string.fit_height,
                R.string.original_size,
                R.string.smart_fit,
            ),
    )

private val ZOOM_STARTS =
    SettingsReaderOptionSpec(
        values = listOf(1, 2, 3, 4),
        labels = listOf(R.string.automatic, R.string.left, R.string.right, R.string.center),
    )

private val HIDE_THRESHOLDS =
    indexed(R.string.pref_highest, R.string.pref_high, R.string.pref_low, R.string.pref_lowest)

// The webtoon stores PageLayout's webtoon value: 0 single page, 1 split.
private val WEBTOON_PAGE_LAYOUTS = indexed(R.string.single_page, R.string.split_double_pages)

private val FLASH_DURATIONS = 100..1500 step 100
private val FLASH_INTERVALS = 1..10
private val AUTO_SCROLL_SPEEDS = 1..20
private val AUTO_FLIP_INTERVALS = 1..30
private val AUTOMATION_DURATIONS = 0..120 step 5
private val SIDE_PADDINGS = 0..25 step 5
private val PAGE_GAPS = 0..32 step 4
private val PRELOAD_SIZES = 4..20 step 2
private val VERTICAL_SEEKBAR_HEIGHTS = 60..100 step 5

// J2K's Left and Right buttons over `reader_vertical_seekbar_dock_left`, held here as 1 and 0.
private val VERTICAL_SEEKBAR_SIDES =
    SettingsReaderOptionSpec(values = listOf(1, 0), labels = listOf(R.string.left, R.string.right))

private val PAGE_LAYOUTS =
    indexed(R.string.single_page, R.string.double_pages, R.string.automatic_orientation, R.string.split_double_pages)

/** The values and labels a list row of the Manga tab offers, for the row and for the settings search. */
@Suppress("CyclomaticComplexMethod", "LongMethod") // Each row maps to its own list.
internal fun SettingsReaderChoice.options(resources: Resources): SettingsReaderOptions =
    when (this) {
        SettingsReaderChoice.READING_MODE -> {
            resources.labels(READING_MODES)
        }

        SettingsReaderChoice.DOUBLE_TAP_SPEED -> {
            resources.labels(DOUBLE_TAP_SPEEDS)
        }

        SettingsReaderChoice.ORIENTATION -> {
            resources.labels(ORIENTATIONS)
        }

        SettingsReaderChoice.BACKGROUND -> {
            resources.labels(BACKGROUNDS)
        }

        SettingsReaderChoice.LANDSCAPE_CUTOUT -> {
            resources.labels(LANDSCAPE_CUTOUTS)
        }

        SettingsReaderChoice.FLASH_DURATION -> {
            resources
                .formatted(values = FLASH_DURATIONS, unitRes = R.string.milliseconds_value)
        }

        SettingsReaderChoice.FLASH_INTERVAL -> {
            resources
                .plurals(values = FLASH_INTERVALS, labelRes = R.plurals.pages_plural)
        }

        SettingsReaderChoice.FLASH_COLOR -> {
            resources.labels(FLASH_COLORS)
        }

        SettingsReaderChoice.AUTO_SCROLL_SPEED -> {
            resources.numbers(AUTO_SCROLL_SPEEDS)
        }

        SettingsReaderChoice.AUTO_FLIP_INTERVAL -> {
            resources
                .plurals(values = AUTO_FLIP_INTERVALS, labelRes = R.plurals.seconds_plural)
        }

        SettingsReaderChoice.AUTOMATION_DURATION -> {
            resources.durations(AUTOMATION_DURATIONS)
        }

        SettingsReaderChoice.PAGER_TAP_ZONES, SettingsReaderChoice.WEBTOON_TAP_ZONES -> {
            resources.labels(TAP_ZONES)
        }

        SettingsReaderChoice.PAGER_INVERT_TAPS, SettingsReaderChoice.WEBTOON_INVERT_TAPS -> {
            resources
                .labels(INVERT_TAPS)
        }

        SettingsReaderChoice.SCALE_TYPE -> {
            resources.labels(SCALE_TYPES)
        }

        SettingsReaderChoice.PAGER_CUTOUT -> {
            resources.labels(PAGER_CUTOUTS)
        }

        SettingsReaderChoice.ZOOM_START -> {
            resources.labels(ZOOM_STARTS)
        }

        SettingsReaderChoice.PAGE_LAYOUT -> {
            resources.labels(PAGE_LAYOUTS)
        }

        SettingsReaderChoice.HIDE_THRESHOLD -> {
            resources.labels(HIDE_THRESHOLDS)
        }

        SettingsReaderChoice.SIDE_PADDING -> {
            resources
                .formatted(values = SIDE_PADDINGS, unitRes = R.string.percent_value)
        }

        SettingsReaderChoice.WEBTOON_PAGE_LAYOUT -> {
            resources.labels(WEBTOON_PAGE_LAYOUTS)
        }

        SettingsReaderChoice.PAGE_GAP -> {
            resources.formatted(values = PAGE_GAPS, unitRes = R.string.dp_value)
        }

        SettingsReaderChoice.VERTICAL_SEEKBAR_HEIGHT -> {
            resources
                .formatted(values = VERTICAL_SEEKBAR_HEIGHTS, unitRes = R.string.percent_value)
        }

        SettingsReaderChoice.VERTICAL_SEEKBAR_SIDE -> {
            resources.labels(VERTICAL_SEEKBAR_SIDES)
        }

        SettingsReaderChoice.PRELOAD -> {
            resources.plurals(values = PRELOAD_SIZES, labelRes = R.plurals.pages_plural)
        }
    }

internal fun SettingsReaderSet.multiChoice(
    resources: Resources,
    stored: Set<String>,
): SettingsMultiChoice =
    SettingsMultiChoice(
        options = labels.map(resources::getString),
        selectedIndices = offered.indices.filterTo(mutableSetOf()) { index -> offered[index] in stored },
        defaultIndices = offered.indices.filterTo(mutableSetOf()) { index -> offered[index] in default },
        noneLabel = resources.getString(R.string.none),
    )
