package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiSlider
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import kotlin.math.roundToInt

@Composable
internal fun SheetHeading(text: String) {
    Text(
        text = text,
        modifier =
            Modifier
                .padding(horizontal = LocalTachiSpacing.current.large)
                .padding(top = LocalTachiSpacing.current.small),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
internal fun SheetLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = LocalTachiSpacing.current.large),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun SwatchRow(content: @Composable () -> Unit) {
    val spacing = LocalTachiSpacing.current

    Row(
        modifier =
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = spacing.large)
                .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}

@Composable
internal fun SwitchRow(
    label: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = TachiTokens.TouchTarget)
                .toggleable(value = isChecked, onValueChange = onCheckedChange, role = Role.Switch)
                .padding(horizontal = spacing.large),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        TachiSwitch(checked = isChecked)
    }
}

@Composable
internal fun SettingSlider(
    label: String,
    valueText: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Column(modifier = Modifier.padding(horizontal = spacing.large)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(text = valueText, style = MaterialTheme.typography.labelLarge)
        }

        val current by rememberUpdatedState(value)
        val currentOnValueChange by rememberUpdatedState(onValueChange)
        val slider = remember(range) { SliderState(value.toFloat(), 0, range.first.toFloat()..range.last.toFloat()) }

        LaunchedEffect(slider) {
            snapshotFlow { current }.collect { stored -> slider.value = stored.toFloat() }
        }

        TachiSlider(
            state = slider,
            onValueChange = { changed ->
                val rounded = changed.roundToInt()

                slider.value = changed

                if (rounded != current) currentOnValueChange(rounded)
            },
            modifier = Modifier.sizeIn(minHeight = TachiTokens.TouchTarget).semantics { contentDescription = label },
        )
    }
}
