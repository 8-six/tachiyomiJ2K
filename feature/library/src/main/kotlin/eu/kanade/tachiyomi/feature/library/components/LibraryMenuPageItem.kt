package eu.kanade.tachiyomi.feature.library.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPageItem
import eu.kanade.tachiyomi.core.ui.components.TachiMenuTitle

/** The entry of the library's menus that opens another page of the menu. */
@Composable
internal fun LibraryMenuPageItem(
    label: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiMenuPageItem(
        title = label,
        onClick = onClick,
        modifier = modifier,
        leadingIcon = { Icon(painter = painterResource(icon), contentDescription = null) },
    )
}

/**
 * The page of a menu that picks one of [options], with the picked one tinted and checked. The options are built with
 * the page, and the column of the menu holds them.
 */
@Suppress("LongParameterList", "UnstableCollections", "UnusedReceiverParameter")
@Composable
internal fun ColumnScope.LibraryMenuChoice(
    title: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onBack: () -> Unit,
    icons: List<Int> = emptyList(),
) {
    TachiMenuTitle(title = title, onBack = onBack)
    options.forEachIndexed { index, option ->
        val isSelected = index == selected

        TachiMenuItem(
            text = { Text(text = option) },
            leadingIcon =
                icons.getOrNull(index)?.let { icon ->
                    { Icon(painter = painterResource(icon), contentDescription = null) }
                },
            trailingIcon =
                if (isSelected) {
                    { Icon(imageVector = Icons.Default.Check, contentDescription = null) }
                } else {
                    null
                },
            isSelected = isSelected,
            onClick = { onSelect(index) },
        )
    }
}
