package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.components.labelRes
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode

const val MANGA_READER_SETTINGS_TAG = "manga_reader_settings"

/** J2K's "for this series" choices: the work's own reading mode and rotation, or the defaults. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderSettingsSheet(
    viewerFlags: Int,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val mode = ReadingMode.fromFlag(viewerFlags)
    val orientation = ReaderOrientation.fromFlag(viewerFlags)
    val defaultLabel = stringResource(R.string.manga_reader_default)

    TachiModalBottomSheet(
        onDismissRequest = { onEvent(MangaReaderEvent.SettingsSheetVisibilityChanged(isVisible = false)) },
        modifier = modifier.testTag(MANGA_READER_SETTINGS_TAG),
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = spacing.large),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            SheetHeading(text = stringResource(R.string.manga_reader_for_this_series), isTitle = true)
            SheetHeading(text = stringResource(R.string.manga_reader_reading_mode))
            Column(modifier = Modifier.selectableGroup()) {
                OptionRow(
                    label = defaultLabel,
                    isSelected = mode == null,
                    onClick = { onEvent(MangaReaderEvent.ReadingModeSelected(null)) },
                )
                ReadingMode.entries.forEach { option ->
                    OptionRow(
                        label = stringResource(option.labelRes()),
                        isSelected = option == mode,
                        onClick = { onEvent(MangaReaderEvent.ReadingModeSelected(option)) },
                    )
                }
            }

            SheetHeading(text = stringResource(R.string.manga_reader_rotation))
            Column(modifier = Modifier.selectableGroup()) {
                OptionRow(
                    label = defaultLabel,
                    isSelected = orientation == null,
                    onClick = { onEvent(MangaReaderEvent.OrientationSelected(null)) },
                )
                ReaderOrientation.entries.forEach { option ->
                    OptionRow(
                        label = stringResource(option.labelRes()),
                        isSelected = option == orientation,
                        onClick = { onEvent(MangaReaderEvent.OrientationSelected(option)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetHeading(
    text: String,
    modifier: Modifier = Modifier,
    isTitle: Boolean = false,
) {
    val spacing = LocalTachiSpacing.current

    Text(
        text = text,
        modifier = modifier.padding(horizontal = spacing.large),
        style = if (isTitle) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall,
        color = if (isTitle) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun OptionRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .sizeIn(minHeight = TachiTokens.TouchTarget)
                .selectable(selected = isSelected, onClick = onClick, role = Role.RadioButton)
                .padding(horizontal = spacing.large),
        horizontalArrangement = Arrangement.spacedBy(spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
