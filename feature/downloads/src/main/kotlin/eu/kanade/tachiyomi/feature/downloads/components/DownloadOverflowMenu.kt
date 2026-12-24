package eu.kanade.tachiyomi.feature.downloads.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem

/**
 * An overflow button with [count] menu entries; [label] names entry `index` and [onSelect] receives the picked index.
 * Indices keep the parameters stable where a list of entries would not be. [isHeading] marks entries that label a
 * group and cannot be picked.
 */
@Suppress("LongParameterList") // The count/label pair keeps callers with parallel entry lists simple.
@Composable
internal fun DownloadOverflowMenu(
    count: Int,
    label: (Int) -> Int,
    contentDescription: String,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isHeading: (Int) -> Boolean = { false },
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier) {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = contentDescription,
            onClick = { isExpanded = true },
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            repeat(count) { index ->
                val isHeadingEntry = isHeading(index)

                TachiMenuItem(
                    text = { Text(stringResource(label(index))) },
                    onClick = {
                        if (!isHeadingEntry) {
                            isExpanded = false
                            onSelect(index)
                        }
                    },
                    enabled = !isHeadingEntry,
                )
            }
        }
    }
}
