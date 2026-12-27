package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiTonalButton

/** What a row asks for, in words. It has the room at its end that an icon button has inside itself. */
@Composable
internal fun RowButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiTonalButton(onClick = onClick, modifier = modifier.padding(end = scaled(8.dp))) { Text(text = label) }
}
