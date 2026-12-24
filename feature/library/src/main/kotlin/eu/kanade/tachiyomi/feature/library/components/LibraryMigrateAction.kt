package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.library.R

/** The selection bar's "Migrate" button, shown while any picked work is online. */
@Composable
internal fun LibraryMigrateAction(onClick: () -> Unit) {
    TachiTooltip(label = stringResource(R.string.library_migrate)) {
        TachiIconButton(onClick = onClick) {
            Icon(
                painter = painterResource(R.drawable.ic_swap_horiz_24dp),
                contentDescription = stringResource(R.string.library_migrate),
            )
        }
    }
}
