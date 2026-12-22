package eu.kanade.tachiyomi.feature.more.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors

/** A J2K overflow row: icon, title and an optional summary, at least 56dp tall. */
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

    ListItem(
        colors = tachiItemColors(),
        supportingContent = summary?.let { text -> { Text(text = text) } },
        leadingContent = { Icon(imageVector = ImageVector.vectorResource(icon), contentDescription = null) },
        trailingContent = trailing,
        modifier = modifier.heightIn(min = 56.dp).then(clickModifier),
    ) {
        Text(text = title)
    }
}
