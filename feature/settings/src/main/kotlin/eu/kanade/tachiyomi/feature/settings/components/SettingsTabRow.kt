package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

/** The tabs under the toolbar of a page that holds two sets of settings. */
@Suppress("UnstableCollections") // The titles come from an enum, so they never change.
@Composable
internal fun SettingsTabRow(
    titles: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    PrimaryTabRow(selectedTabIndex = selected, modifier = modifier) {
        titles.forEachIndexed { index, titleRes ->
            Tab(
                selected = index == selected,
                onClick = { onSelect(index) },
                modifier = Modifier.heightIn(min = TachiTokens.TouchTarget),
                text = { Text(text = stringResource(titleRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}
