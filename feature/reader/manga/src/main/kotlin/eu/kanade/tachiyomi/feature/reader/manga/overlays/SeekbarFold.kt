package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiCheckRow
import eu.kanade.tachiyomi.core.ui.components.TachiStepperRow
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiValueRow
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.components.labelRes
import eu.kanade.tachiyomi.feature.reader.manga.state.DisplaySettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderFold
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSwitchRow
import eu.kanade.tachiyomi.core.ui.R as UiR

// J2K's slider of the vertical bar's height.
private val HEIGHT_RANGE = 60..100
private const val HEIGHT_STEP = 5

/** J2K's vertical seekbar: the modes that use it, how tall it is and its side. */
@Composable
internal fun seekbarFold(
    settings: MangaReaderSettings,
    onChange: (DisplaySettingChange) -> Unit,
): ReaderFold {
    val height = settings.verticalSeekbarHeightPercent
    val modes = settings.verticalSeekbarModes.size

    return ReaderFold(
        label = stringResource(R.string.manga_reader_vertical_bar),
        summary =
            if (modes == 0) {
                stringResource(R.string.manga_reader_no_modes)
            } else {
                listOf(
                    pluralStringResource(
                        id = R.plurals.manga_reader_mode_count,
                        count = modes,
                        formatArgs = arrayOf<Any>(modes),
                    ),
                    stringResource(R.string.manga_reader_height_summary, height),
                ).joinToString(SUMMARY_SEPARATOR)
            },
    ) {
        SeekbarModesRow(modes = settings.verticalSeekbarModes, onChange = onChange)
        TachiStepperRow(
            label = stringResource(R.string.manga_reader_vertical_seekbar_height),
            value = height,
            range = HEIGHT_RANGE,
            valueText = stringResource(R.string.manga_reader_percent, height),
            onValueChange = { value -> onChange(DisplaySettingChange.SeekbarHeight(value)) },
            step = HEIGHT_STEP,
        )
        ReaderSwitchRow(
            label = stringResource(R.string.manga_reader_vertical_seekbar_left),
            isChecked = settings.isVerticalSeekbarDockedLeft,
            onCheckedChange = { isChecked -> onChange(DisplaySettingChange.SeekbarDockedLeft(isChecked)) },
        )
    }
}

@Suppress("UnstableCollections") // Sets are allowlisted as stable in config/compose-stability.conf.
@Composable
private fun SeekbarModesRow(
    modes: Set<ReadingMode>,
    onChange: (DisplaySettingChange) -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val label = stringResource(R.string.manga_reader_vertical_seekbar)
    val names = ReadingMode.entries.associateWith { mode -> stringResource(mode.labelRes()) }

    TachiValueRow(
        label = label,
        value =
            names
                .filterKeys { mode -> mode in modes }
                .values
                .joinToString()
                .ifEmpty { stringResource(R.string.manga_reader_no_modes) },
        onClick = { isOpen = true },
    )

    if (isOpen) {
        TachiAlertDialog(
            onDismissRequest = { isOpen = false },
            title = { Text(text = label) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    for ((mode, name) in names) {
                        TachiCheckRow(
                            isChecked = mode in modes,
                            onCheckedChange = { isVertical ->
                                onChange(DisplaySettingChange.SeekbarMode(mode, isVertical))
                            },
                        ) {
                            Text(text = name)
                        }
                    }
                }
            },
            confirmButton = {
                TachiTextButton(onClick = { isOpen = false }) { Text(text = stringResource(UiR.string.ui_ok)) }
            },
        )
    }
}
