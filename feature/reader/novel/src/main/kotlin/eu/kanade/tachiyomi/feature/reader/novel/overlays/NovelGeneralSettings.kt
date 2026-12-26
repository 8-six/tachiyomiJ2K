package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.components.labelRes
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderBrightnessSettings
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChoiceChips
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSheetHeading
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSlider
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSliderSpec
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSwitchRow
import eu.kanade.tachiyomi.feature.reader.shared.labelRes
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

const val NOVEL_READER_FULLSCREEN_TAG = "novel_reader_fullscreen"
const val NOVEL_READER_ROTATION_TAG = "novel_reader_rotation"

/** The general tab, in the manga reader's order: this series' choices, the display, then auto-scroll. */
@Composable
internal fun NovelGeneralSettings(
    settings: NovelReaderSettings,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onChange: (NovelReaderSettings) -> Unit = { changed -> onEvent(NovelReaderEvent.SettingsChanged(changed)) }
    val default = stringResource(SharedR.string.reader_default)

    Column(modifier = modifier) {
        ReaderSheetHeading(text = stringResource(SharedR.string.reader_for_this_series), isTitle = true)
        ReaderSheetHeading(text = stringResource(SharedR.string.reader_reading_mode))
        ReaderChoiceChips(
            options = listOf(null) + NovelReadingMode.entries,
            selected = settings.seriesReadingMode,
            label = { mode -> stringResource(mode.labelRes()) },
            onSelect = { mode -> onEvent(NovelReaderEvent.ReadingModeSelected(mode)) },
        )
        // Kept in the work's viewer flags, as J2K does.
        ReaderSheetHeading(text = stringResource(SharedR.string.reader_rotation))
        ReaderChoiceChips(
            options = listOf(null) + ReaderOrientation.entries,
            selected = settings.seriesOrientation,
            label = { orientation -> orientation?.let { stringResource(it.labelRes()) } ?: default },
            onSelect = { orientation -> onChange(settings.copy(seriesOrientation = orientation)) },
            modifier = Modifier.testTag(NOVEL_READER_ROTATION_TAG),
        )
        ReaderSheetHeading(text = stringResource(SharedR.string.reader_display), isTitle = true)
        DisplaySwitches(settings = settings, onChange = onChange)
        ReaderBrightnessSettings(
            brightness = settings.brightness,
            onChange = { brightness -> onChange(settings.copy(brightness = brightness)) },
        )
        ReaderSheetHeading(text = stringResource(SharedR.string.reader_auto_scroll), isTitle = true)
        ReaderSlider(
            spec =
                ReaderSliderSpec(
                    label = stringResource(R.string.novel_reader_auto_scroll_speed),
                    range = NovelReaderSettings.AutoScrollSpeeds,
                ),
            value = settings.autoScrollSpeed,
            onValueChange = { value -> onChange(settings.copy(autoScrollSpeed = value)) },
        )
    }
}

@Composable
private fun DisplaySwitches(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        ReaderSwitchRow(
            label = stringResource(SharedR.string.reader_fullscreen),
            isChecked = settings.isFullscreen,
            onCheckedChange = { isChecked -> onChange(settings.copy(isFullscreen = isChecked)) },
            modifier = Modifier.testTag(NOVEL_READER_FULLSCREEN_TAG),
        )
        ReaderSwitchRow(
            label = stringResource(SharedR.string.reader_keep_screen_on),
            isChecked = settings.isKeepScreenOn,
            onCheckedChange = { isChecked -> onChange(settings.copy(isKeepScreenOn = isChecked)) },
        )
        ReaderSwitchRow(
            label = stringResource(SharedR.string.reader_show_page_number),
            isChecked = settings.isPageNumberShown,
            onCheckedChange = { isChecked -> onChange(settings.copy(isPageNumberShown = isChecked)) },
        )

        // One chapter at a time always ends in the transition.
        if (settings.readingMode != NovelReadingMode.CHAPTER) {
            ReaderSwitchRow(
                label = stringResource(SharedR.string.reader_always_show_transition),
                isChecked = settings.isTransitionAlwaysShown,
                onCheckedChange = { isChecked -> onChange(settings.copy(isTransitionAlwaysShown = isChecked)) },
            )
        }

        // The other modes scroll, with no page to turn.
        if (settings.readingMode == NovelReadingMode.PAGED) {
            ReaderSwitchRow(
                label = stringResource(SharedR.string.reader_page_transitions),
                isChecked = settings.isPageAnimated,
                onCheckedChange = { isChecked -> onChange(settings.copy(isPageAnimated = isChecked)) },
            )
        }
    }
}
