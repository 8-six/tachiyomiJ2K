package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.preferences.FlashColor
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.AUTOMATION_DURATION_RANGE
import eu.kanade.tachiyomi.feature.reader.manga.state.AUTO_FLIP_INTERVAL_RANGE
import eu.kanade.tachiyomi.feature.reader.manga.state.AUTO_SCROLL_SPEED_RANGE
import eu.kanade.tachiyomi.feature.reader.manga.state.AutomationSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.FLASH_DURATION_RANGE
import eu.kanade.tachiyomi.feature.reader.manga.state.FLASH_INTERVAL_RANGE
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChoiceChips
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSheetHeading
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSlider
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSliderSpec
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSwitchRow
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

// J2K's slider steps: five minutes for the duration and 100 ms for the flash.
private const val DURATION_STEP = 5
private const val FLASH_DURATION_STEP = 100

/** J2K's auto-scroll dialog and the general tab's page change flash, as one section of the reader sheet. */
@Composable
internal fun ReaderAutomationSettings(
    settings: MangaReaderSettings,
    onChange: (AutomationSettingChange) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        ReaderSheetHeading(text = stringResource(SharedR.string.reader_auto_scroll), isTitle = true)
        ReaderSlider(
            spec =
                ReaderSliderSpec(
                    label = stringResource(R.string.manga_reader_automation_scroll_speed),
                    range = AUTO_SCROLL_SPEED_RANGE,
                ),
            value = settings.autoScrollSpeed,
            onValueChange = { value -> onChange(AutomationSettingChange.ScrollSpeed(value)) },
        )
        ReaderSlider(
            spec =
                ReaderSliderSpec(
                    label = stringResource(R.string.manga_reader_automation_flip_interval),
                    range = AUTO_FLIP_INTERVAL_RANGE,
                ),
            value = settings.autoFlipInterval,
            onValueChange = { value -> onChange(AutomationSettingChange.FlipInterval(value)) },
        )
        ReaderSlider(
            spec =
                ReaderSliderSpec(
                    label = stringResource(R.string.manga_reader_automation_duration),
                    range = AUTOMATION_DURATION_RANGE,
                    step = DURATION_STEP,
                ),
            value = settings.automationDuration,
            onValueChange = { value -> onChange(AutomationSettingChange.Duration(value)) },
        )
        ReaderSwitchRow(
            label = stringResource(R.string.manga_reader_flash_on_page_change),
            isChecked = settings.isFlashOnPageChange,
            onCheckedChange = { isChecked -> onChange(AutomationSettingChange.FlashEnabled(isChecked)) },
        )

        // As in J2K, the flash's own settings show only while it is on.
        if (settings.isFlashOnPageChange) FlashSettings(settings = settings, onChange = onChange)
    }
}

@Composable
private fun FlashSettings(
    settings: MangaReaderSettings,
    onChange: (AutomationSettingChange) -> Unit,
) {
    ReaderSlider(
        spec =
            ReaderSliderSpec(
                label = stringResource(R.string.manga_reader_flash_duration),
                range = FLASH_DURATION_RANGE,
                step = FLASH_DURATION_STEP,
            ),
        value = settings.flashDurationMillis,
        onValueChange = { value -> onChange(AutomationSettingChange.FlashDuration(value)) },
    )
    ReaderSlider(
        spec =
            ReaderSliderSpec(
                label = stringResource(R.string.manga_reader_flash_interval),
                range = FLASH_INTERVAL_RANGE,
            ),
        value = settings.flashPageInterval,
        onValueChange = { value -> onChange(AutomationSettingChange.FlashInterval(value)) },
    )
    ReaderSheetHeading(text = stringResource(R.string.manga_reader_flash_with))
    ReaderChoiceChips(
        options = FlashColor.entries,
        selected = settings.flashColor,
        label = { option -> stringResource(option.labelRes()) },
        onSelect = { option -> onChange(AutomationSettingChange.Flash(option)) },
    )
}

@StringRes
private fun FlashColor.labelRes(): Int =
    when (this) {
        FlashColor.BLACK -> R.string.manga_reader_flash_black
        FlashColor.WHITE -> R.string.manga_reader_flash_white
        FlashColor.WHITE_BLACK -> R.string.manga_reader_flash_white_then_black
    }
