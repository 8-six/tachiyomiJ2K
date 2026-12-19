package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

/** J2K's Manga | Novel tabs under the Reader page's toolbar. */
@Composable
internal fun SettingsReaderTabRow(
    selected: SettingsReaderTab,
    onSelect: (SettingsReaderTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    PrimaryTabRow(selectedTabIndex = selected.ordinal, modifier = modifier) {
        SettingsReaderTab.entries.forEach { tab ->
            Tab(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                modifier = Modifier.heightIn(min = TachiTokens.TouchTarget),
                text = { Text(text = stringResource(tab.titleRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}
