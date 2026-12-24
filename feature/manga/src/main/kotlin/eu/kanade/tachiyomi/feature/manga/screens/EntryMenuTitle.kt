package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.manga.R

/** The first line of a submenu that took the menu's place: its title, which goes back. */
@Composable
internal fun EntryMenuTitle(
    title: Int,
    onBack: () -> Unit,
) {
    Column {
        TachiMenuItem(
            text = { Text(stringResource(title), style = MaterialTheme.typography.titleSmall) },
            leadingIcon = {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.entry_menu_back))
            },
            onClick = onBack,
        )
        TachiDivider()
    }
}
