package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiExtendedFab
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.library.R

/** A button over the list that opens the categories, to go to one. */
@Composable
internal fun LibraryCategoryButton(
    jumps: LibraryJumps,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val label = stringResource(R.string.library_categories)

    Box(modifier = modifier) {
        TachiExtendedFab(expanded = false, onClick = { isOpen = true }, label = label, description = label) {
            Icon(painter = painterResource(R.drawable.ic_label_24dp), contentDescription = null)
        }

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            jumps.titles.forEachIndexed { index, title ->
                TachiMenuItem(
                    text = { Text(text = title) },
                    isSelected = index == jumps.current,
                    onClick = {
                        isOpen = false
                        onPick(index)
                    },
                )
            }
        }
    }
}
