package eu.kanade.tachiyomi.feature.settings.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.launchPicker
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsActionRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsMultiChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsLutStatus
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderSet
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderState
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderToggle
import eu.kanade.tachiyomi.feature.settings.state.isOn
import eu.kanade.tachiyomi.feature.settings.state.value
import eu.kanade.tachiyomi.feature.settings.state.values

// J2K's PageLayout values of the paged reader that the double page rows depend on.
private const val PAGE_LAYOUT_SINGLE = 0
private const val PAGE_LAYOUT_AUTOMATIC = 2

@Composable
internal fun ReaderSwitchRow(
    toggle: SettingsReaderToggle,
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsSwitchRow(
        item = toggle.item,
        checked = reader.isOn(toggle),
        onCheckedChange = { isEnabled -> onEvent(SettingsEvent.ReaderToggleChanged(toggle, isEnabled)) },
        marks = marks,
    )
}

@Composable
internal fun ReaderChoiceRow(
    choice: SettingsReaderChoice,
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val options = choice.options(LocalResources.current)

    SettingsChoiceRow(
        item = choice.item,
        choice = options.choice(stored = reader.value(choice), default = choice.default),
        onSelect = { index -> onEvent(SettingsEvent.ReaderChoiceChanged(choice, options.values[index])) },
        marks = marks,
    )
}

@Composable
internal fun PageLayoutRows(
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val layout = reader.value(SettingsReaderChoice.PAGE_LAYOUT)

    ReaderChoiceRow(
        choice = SettingsReaderChoice.PAGE_LAYOUT,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )

    if (layout == PAGE_LAYOUT_AUTOMATIC) {
        SettingsInfoText(textRes = R.string.automatic_can_still_switch)
        ReaderSwitchRow(
            toggle = SettingsReaderToggle.AUTOMATIC_SPLITS,
            reader = reader,
            onEvent = onEvent,
            marks = marks,
        )
    }

    if (layout != PAGE_LAYOUT_SINGLE) {
        ReaderSwitchRow(
            toggle = SettingsReaderToggle.INVERT_DOUBLE_PAGES,
            reader = reader,
            onEvent = onEvent,
            marks = marks,
        )
    }
}

// As in J2K, the cutout rows show only on a screen that has a cutout.
@Composable
internal fun hasDisplayCutout(): Boolean {
    val insets = WindowInsets.displayCutout
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current

    return insets.getTop(density) + insets.getBottom(density) + insets.getLeft(density, direction) +
        insets.getRight(density, direction) > 0
}

/** A multi-select row over one of the sets, labelled with the set's own labels. */
@Composable
internal fun ReaderSetRow(
    set: SettingsReaderSet,
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val stored = reader.values(set)

    SettingsMultiChoiceRow(
        item = set.item,
        choice = set.multiChoice(resources = LocalResources.current, stored = stored),
        onConfirm = { indices ->
            val picked = indices.map { index -> set.offered[index] }.toSet()

            onEvent(SettingsEvent.ReaderSetChanged(set = set, values = set.merge(stored = stored, picked = picked)))
        },
        marks = marks,
    )
}

/** J2K's LUT file row: picks a `.cube` document, which the reader keeps a copy of and turns on. */
@Composable
internal fun ReaderLutRow(
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val currentOnEvent by rememberUpdatedState(onEvent)
    val context = LocalContext.current
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { chosen -> currentOnEvent(SettingsEvent.ReaderLutFileChosen(chosen.toString())) }
        }

    SettingsActionRow(
        item = SettingsReaderItems.lut,
        onClick = { context.launchPicker { picker.launch(arrayOf(ANY_FILE)) } },
        marks = marks,
        summary = reader.lutName.ifBlank { stringResource(R.string.none) },
    )

    reader.lutStatus?.let { status ->
        Text(
            text =
                stringResource(
                    if (status == SettingsLutStatus.LOADED) {
                        R.string.reader_color_lut_loaded
                    } else {
                        R.string.reader_color_lut_unusable
                    },
                ),
            modifier =
                Modifier
                    .padding(horizontal = LocalTachiSpacing.current.large)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag(SETTINGS_LUT_STATUS_TAG),
            color =
                if (status == SettingsLutStatus.LOADED) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

const val SETTINGS_LUT_STATUS_TAG = "settings_lut_status"

// A `.cube` file has no registered MIME type, so the picker offers every file, as J2K's does.
private const val ANY_FILE = "*/*"
