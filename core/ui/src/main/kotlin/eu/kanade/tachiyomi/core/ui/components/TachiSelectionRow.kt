package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.R

/**
 * [TachiSelectionTopBar] inside the search card of a page, for [TachiSelectionSwap]: each button stands where the
 * search has its own.
 */
@Suppress("LongParameterList") // The counted label and one callback for each button.
@Composable
fun TachiSelectionRow(
    count: Int,
    label: @Composable (count: Int) -> String,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onInvert: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(TachiTokens.TouchTarget), contentAlignment = Alignment.Center) {
            TachiIconButton(
                icon = Icons.Default.Close,
                contentDescription = stringResource(R.string.ui_selection_close),
                onClick = onClose,
            )
        }

        ProvideTextStyle(MaterialTheme.typography.titleMedium) {
            TachiSelectionCount(count = count, label = label, modifier = Modifier.weight(1f))
        }

        TachiSelectionPicks(onSelectAll = onSelectAll, onInvert = onInvert)
    }
}
