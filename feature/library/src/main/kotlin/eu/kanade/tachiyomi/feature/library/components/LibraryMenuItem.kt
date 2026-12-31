package eu.kanade.tachiyomi.feature.library.components

import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem

/** An entry of the library's menus: an icon and a name, tinted while [isSelected]. */
@Suppress("LongParameterList") // What the row shows and does.
@Composable
internal fun LibraryMenuItem(
    label: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    TachiMenuItem(
        text = { Text(text = label) },
        leadingIcon = { Icon(painter = painterResource(icon), contentDescription = null) },
        trailingIcon = trailingIcon,
        isSelected = isSelected,
        onClick = onClick,
        modifier = modifier,
    )
}
