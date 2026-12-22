package eu.kanade.tachiyomi.feature.more.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors

/** A J2K overflow row: icon, title and an optional summary. */
@Suppress("LongParameterList") // Optional summary and trailing slot mirror ListItem's own slots.
@Composable
internal fun MoreRow(
    @DrawableRes icon: Int,
    title: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    summary: String? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    val clickModifier = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier

    TachiListItem(
        colors = tachiItemColors(),
        supportingContent = summary?.let { text -> { Text(text = text) } },
        leadingContent = { Icon(imageVector = ImageVector.vectorResource(icon), contentDescription = null) },
        trailingContent = trailing,
        modifier = modifier.then(clickModifier),
    ) {
        Text(text = title)
    }
}
