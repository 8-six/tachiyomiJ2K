package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.core.ui.R as UiR

/**
 * The multi-select rows of Settings > Reader, with the values each offers in J2K's order and J2K's default. A stored
 * value the row does not offer, such as J2K's chapter list button, is kept when the row is changed. [labels] name the
 * [offered] values, in the same order.
 */
enum class SettingsReaderSet(
    val item: SettingsItem,
    val offered: List<String>,
    val default: Set<String>,
    @StringRes val labels: List<Int>,
) {
    // J2K's ReaderBottomButton values.
    BOTTOM_BUTTONS(
        item = SettingsReaderItems.bottomButtons,
        offered = listOf("vc", "wb", "rm", "rot", "cbp", "cbw", "pl", "sdp"),
        default = setOf("vc", "wb", "pl", "cbw"),
        labels =
            listOf(
                R.string.view_chapters,
                UiR.string.ui_open_in_webview,
                R.string.reading_mode,
                R.string.rotation,
                R.string.crop_borders_paged,
                R.string.crop_borders_webtoon,
                R.string.page_layout,
                R.string.shift_double_pages,
            ),
    ),

    // ReadingModeType values: the three pagers, the long strip and the long strip with gaps.
    VERTICAL_SEEKBAR_MODES(
        item = SettingsReaderItems.verticalSeekbar,
        offered = listOf("1", "2", "3", "4", "5"),
        default = setOf("4", "5"),
        labels =
            listOf(
                R.string.left_to_right_viewer,
                R.string.right_to_left_viewer,
                R.string.vertical_viewer,
                R.string.long_strip,
                R.string.continuous_vertical,
            ),
    ),
    ;

    /** The stored set after the row picked [picked] of its [offered] values. */
    fun merge(
        stored: Set<String>,
        picked: Set<String>,
    ): Set<String> =
        stored.filterNot { value -> value in offered }.toSet() + picked.filter { value -> value in offered }
}
