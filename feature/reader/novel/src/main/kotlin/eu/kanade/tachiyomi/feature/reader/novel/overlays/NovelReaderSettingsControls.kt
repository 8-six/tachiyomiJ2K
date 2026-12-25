package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.fadesAtEdges

@Composable
internal fun SheetLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = LocalTachiSpacing.current.large),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Colours that scroll sideways, fading where there are more. */
@Composable
internal fun SwatchRow(
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    content: @Composable () -> Unit,
) {
    val spacing = LocalTachiSpacing.current
    val scroll = rememberScrollState()

    Row(
        modifier =
            Modifier
                .fadesAtEdges(scroll)
                .horizontalScroll(scroll)
                .padding(horizontal = spacing.large)
                .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
        verticalAlignment = verticalAlignment,
    ) {
        content()
    }
}
