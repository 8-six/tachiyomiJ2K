package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceRow
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import eu.kanade.tachiyomi.core.ui.components.TachiSwitchRow
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.feature.reader.shared.R
import eu.kanade.tachiyomi.feature.reader.shared.ReaderBrightness

const val READER_BRIGHTNESS_SWITCH_TAG = "reader_brightness_switch"

@Composable
fun ReaderSwitchRow(
    label: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiSwitchRow(
        isChecked = isChecked,
        onCheckedChange = onCheckedChange,
        modifier = modifier.tachiCard(),
        edge = TachiTokens.ListHorizontalMargin,
    ) {
        Text(text = label, modifier = Modifier.weight(1f))
    }
}

/** One choice out of [options], picked in a dialog over the sheet. */
@Suppress("UnstableCollections", "LongParameterList") // Lists are allowlisted in config/compose-stability.conf.
@Composable
fun <T> ReaderChoiceRow(
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiChoiceRow(
        label = label,
        options = options.map { option -> optionLabel(option) },
        selected = options.indexOf(selected),
        onSelect = { index -> onSelect(options[index]) },
        modifier = modifier,
    )
}

/** J2K's custom brightness on one line: the value, and the switch that applies it. */
@Composable
fun ReaderBrightnessRow(
    brightness: ReaderBrightness,
    onChange: (ReaderBrightness) -> Unit,
    modifier: Modifier = Modifier,
) {
    val switchLabel = stringResource(R.string.reader_custom_brightness)

    ReaderSliderRow(
        label = stringResource(R.string.reader_brightness),
        value = brightness.value,
        range = ReaderBrightness.VALUES,
        onValueChange = { value -> onChange(brightness.copy(value = value)) },
        modifier = modifier,
        valueText = stringResource(R.string.reader_brightness_value, brightness.value),
        isEnabled = brightness.isCustom,
    ) {
        Box(
            modifier =
                Modifier
                    .testTag(READER_BRIGHTNESS_SWITCH_TAG)
                    .semantics { contentDescription = switchLabel }
                    .heightIn(min = TachiTokens.TouchTarget)
                    .toggleable(
                        value = brightness.isCustom,
                        role = Role.Switch,
                        onValueChange = { isCustom -> onChange(brightness.copy(isCustom = isCustom)) },
                    ),
            contentAlignment = Alignment.Center,
        ) {
            TachiSwitch(checked = brightness.isCustom)
        }
    }
}
