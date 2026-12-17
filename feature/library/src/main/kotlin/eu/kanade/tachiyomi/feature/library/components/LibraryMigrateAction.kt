package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent

/** The selection bar's "Migrate" button, shown while one online work is picked. */
@Composable
internal fun LibraryMigrateAction(
    key: WorkKey,
    onEvent: (LibraryEvent) -> Unit,
) {
    IconButton(onClick = { onEvent(LibraryEvent.MigrateClicked(key)) }) {
        Icon(
            painter = painterResource(R.drawable.ic_swap_horiz_24dp),
            contentDescription = stringResource(R.string.library_migrate),
        )
    }
}
