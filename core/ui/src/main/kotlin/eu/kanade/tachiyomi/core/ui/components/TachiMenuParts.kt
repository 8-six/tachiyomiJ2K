package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.R

private val LabelEdge = 16.dp
private val LabelGap = 8.dp
private val GroupGap = 4.dp

/** What a menu acts on, at its top. */
@Composable
fun TachiMenuLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(horizontal = scaled(LabelEdge), vertical = scaled(LabelGap)),
    )
}

/** The line between two groups of a menu. */
@Composable
fun TachiMenuDivider(modifier: Modifier = Modifier) {
    TachiDivider(
        modifier = modifier.padding(vertical = scaled(GroupGap)),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

/** The name of a page that a menu opened in its place; a tap goes back. */
@Composable
fun TachiMenuTitle(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        TachiMenuItem(
            text = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
            leadingIcon = {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.ui_back))
            },
            onClick = onBack,
        )
        TachiMenuDivider()
    }
}

/** The entry that opens another page of the menu. */
@Composable
fun TachiMenuPageItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    TachiMenuItem(
        text = { Text(title) },
        leadingIcon = leadingIcon,
        trailingIcon = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        onClick = onClick,
        modifier = modifier,
    )
}
