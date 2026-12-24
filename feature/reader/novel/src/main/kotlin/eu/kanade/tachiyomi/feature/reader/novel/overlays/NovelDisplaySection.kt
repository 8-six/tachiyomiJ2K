package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.shared.labelRes
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

const val NOVEL_READER_FULLSCREEN_TAG = "novel_reader_fullscreen"
const val NOVEL_READER_ROTATION_TAG = "novel_reader_rotation"

/** Fullscreen, shared with the manga reader, and this series' rotation, kept in its viewer flags as J2K does. */
@Composable
internal fun NovelDisplaySection(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        SheetHeading(text = stringResource(R.string.novel_reader_display))
        Column(modifier = Modifier.testTag(NOVEL_READER_FULLSCREEN_TAG)) {
            SwitchRow(
                label = stringResource(R.string.novel_reader_fullscreen),
                isChecked = settings.isFullscreen,
                onCheckedChange = { isChecked -> onChange(settings.copy(isFullscreen = isChecked)) },
            )
        }

        SheetLabel(text = stringResource(SharedR.string.reader_rotation))
        Text(
            text = stringResource(R.string.novel_reader_for_this_series),
            modifier = Modifier.padding(horizontal = spacing.large),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            modifier =
                Modifier
                    .padding(horizontal = spacing.large)
                    .selectableGroup()
                    .testTag(NOVEL_READER_ROTATION_TAG),
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            (listOf(null) + ReaderOrientation.entries).forEach { orientation ->
                TachiFilterChip(
                    label =
                        stringResource(orientation?.labelRes() ?: R.string.novel_reader_rotation_default),
                    selected = settings.seriesOrientation == orientation,
                    onClick = { onChange(settings.copy(seriesOrientation = orientation)) },
                )
            }
        }
    }
}
