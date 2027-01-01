package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.preferences.FlashColor
import eu.kanade.tachiyomi.core.ui.components.TachiOptionalRows
import eu.kanade.tachiyomi.core.ui.components.TachiStepperRow
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.AUTOMATION_DURATION_RANGE
import eu.kanade.tachiyomi.feature.reader.manga.state.AUTO_FLIP_INTERVAL_RANGE
import eu.kanade.tachiyomi.feature.reader.manga.state.AUTO_SCROLL_SPEED_RANGE
import eu.kanade.tachiyomi.feature.reader.manga.state.AutomationSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.FLASH_DURATION_RANGE
import eu.kanade.tachiyomi.feature.reader.manga.state.FLASH_INTERVAL_RANGE
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChoiceRow
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderFold
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSwitchRow
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

/** Between the parts of a fold's summary. */
internal const val SUMMARY_SEPARATOR = " · "

// J2K's steps: five minutes for the duration and 100 ms for the flash.
private const val DURATION_STEP = 5
private const val FLASH_DURATION_STEP = 100

/** J2K's auto-scroll dialog, with the pace of the viewer in use, and the page change flash. */
@Composable
internal fun automationFold(
    settings: MangaReaderSettings,
    isPaged: Boolean,
    onChange: (AutomationSettingChange) -> Unit,
): ReaderFold {
    val pace =
        if (isPaged) {
            stringResource(R.string.manga_reader_seconds_per_page, settings.autoFlipInterval)
        } else {
            stringResource(SharedR.string.reader_speed_summary, settings.autoScrollSpeed)
        }

    val stop =
        if (settings.automationDuration == 0) {
            stringResource(R.string.manga_reader_never_stops)
        } else {
            stringResource(R.string.manga_reader_stops_after, settings.automationDuration)
        }

    return ReaderFold(
        label = stringResource(R.string.manga_reader_automation),
        summary = "$pace$SUMMARY_SEPARATOR$stop",
    ) {
        PaceRow(settings = settings, isPaged = isPaged, onChange = onChange)
        TachiStepperRow(
            label = stringResource(R.string.manga_reader_automation_duration),
            value = settings.automationDuration,
            range = AUTOMATION_DURATION_RANGE,
            valueText =
                if (settings.automationDuration == 0) {
                    stringResource(R.string.manga_reader_never)
                } else {
                    stringResource(R.string.manga_reader_minutes, settings.automationDuration)
                },
            onValueChange = { value -> onChange(AutomationSettingChange.Duration(value)) },
            step = DURATION_STEP,
        )
        ReaderSwitchRow(
            label = stringResource(R.string.manga_reader_flash_on_page_change),
            isChecked = settings.isFlashOnPageChange,
            onCheckedChange = { isChecked -> onChange(AutomationSettingChange.FlashEnabled(isChecked)) },
        )

        // As in J2K, the flash's own settings show only while it is on.
        TachiOptionalRows(isVisible = settings.isFlashOnPageChange) {
            FlashRows(settings = settings, onChange = onChange)
        }
    }
}

@Composable
private fun PaceRow(
    settings: MangaReaderSettings,
    isPaged: Boolean,
    onChange: (AutomationSettingChange) -> Unit,
) {
    if (isPaged) {
        TachiStepperRow(
            label = stringResource(R.string.manga_reader_automation_flip_interval),
            value = settings.autoFlipInterval,
            range = AUTO_FLIP_INTERVAL_RANGE,
            valueText = stringResource(R.string.manga_reader_seconds, settings.autoFlipInterval),
            onValueChange = { value -> onChange(AutomationSettingChange.FlipInterval(value)) },
        )
    } else {
        TachiStepperRow(
            label = stringResource(SharedR.string.reader_speed),
            value = settings.autoScrollSpeed,
            range = AUTO_SCROLL_SPEED_RANGE,
            valueText = settings.autoScrollSpeed.toString(),
            onValueChange = { value -> onChange(AutomationSettingChange.ScrollSpeed(value)) },
        )
    }
}

@Composable
private fun FlashRows(
    settings: MangaReaderSettings,
    onChange: (AutomationSettingChange) -> Unit,
) {
    val interval = settings.flashPageInterval

    TachiStepperRow(
        label = stringResource(R.string.manga_reader_flash_duration),
        value = settings.flashDurationMillis,
        range = FLASH_DURATION_RANGE,
        valueText = stringResource(R.string.manga_reader_millis, settings.flashDurationMillis),
        onValueChange = { value -> onChange(AutomationSettingChange.FlashDuration(value)) },
        step = FLASH_DURATION_STEP,
    )
    TachiStepperRow(
        label = stringResource(R.string.manga_reader_flash_interval),
        value = interval,
        range = FLASH_INTERVAL_RANGE,
        valueText =
            pluralStringResource(
                id = R.plurals.manga_reader_page_count,
                count = interval,
                formatArgs = arrayOf<Any>(interval),
            ),
        onValueChange = { value -> onChange(AutomationSettingChange.FlashInterval(value)) },
    )
    ReaderChoiceRow(
        label = stringResource(R.string.manga_reader_flash_with),
        options = FlashColor.entries,
        selected = settings.flashColor,
        optionLabel = { option -> stringResource(option.labelRes()) },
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
