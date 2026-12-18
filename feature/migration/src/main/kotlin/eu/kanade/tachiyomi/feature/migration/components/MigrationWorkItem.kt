package eu.kanade.tachiyomi.feature.migration.components

import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.data.migration.MigrationLibraryWork

/** One library work of the picked source; a tap opens its migration, as J2K's `MangaHolder` does. */
@Composable
internal fun MigrationWorkItem(
    work: MigrationLibraryWork,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListItem(modifier = modifier.clickable(role = Role.Button, onClick = onClick)) {
        Text(text = work.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
