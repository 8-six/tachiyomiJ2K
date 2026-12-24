package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryCategorySwitcher

/** J2K's category picker under the header while one category shows. */
@Composable
internal fun LibraryCategoryMenu(
    switcher: LibraryCategorySwitcher,
    isExpanded: Boolean,
    isItemCountShown: Boolean,
    onPick: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    TachiDropdownMenu(expanded = isExpanded, onDismissRequest = onDismiss) {
        switcher.choices.forEachIndexed { index, choice ->
            val name = choice.name ?: stringResource(R.string.library_category_default)

            TachiMenuItem(
                text = { Text(text = if (isItemCountShown) "$name (${choice.count})" else name) },
                trailingIcon =
                    if (index == switcher.current) {
                        { Icon(painter = painterResource(R.drawable.ic_check_24dp), contentDescription = null) }
                    } else {
                        null
                    },
                onClick = {
                    onDismiss()
                    onPick(choice.id)
                },
            )
        }
    }
}
