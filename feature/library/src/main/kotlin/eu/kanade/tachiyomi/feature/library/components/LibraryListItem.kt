package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiWorkRow
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem

private val ListNovelMarkSize = 18.dp

/** One entry of the library list: a small square cover, the title and author, and the badge. */
@Suppress("LongParameterList") // Entry, the two clicks and the cover flags are separate stable inputs.
@Composable
internal fun LibraryListItem(
    entry: LibraryEntryItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    isOutlined: Boolean = true,
    isSourceBadgeShown: Boolean = false,
    isSelected: Boolean = false,
) {
    val resources = LocalResources.current
    val author = entry.authorText()

    TachiWorkRow(
        title = entry.title,
        cover = {
            LibraryCover(
                entry = entry,
                shape = MaterialTheme.shapes.small,
                isOutlined = isOutlined || isSelected,
                isBehindTitleShown = false,
                isBadgeShown = false,
                isSourceBadgeShown = isSourceBadgeShown,
                isSelected = isSelected,
                novelMarkSize = ListNovelMarkSize,
            )
        },
        modifier =
            modifier
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .clearAndSetSemantics {
                    contentDescription = libraryEntryDescription(entry, resources)
                    role = Role.Button
                    selected = isSelected
                },
        supportingContent =
            author?.let { name ->
                { Text(text = name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
        trailingContent = { LibraryCoverBadge(badge = entry.badge) },
        containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
    )
}

@Preview(widthDp = 360)
@Composable
private fun LibraryListItemPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryListItem(
            entry = previewEntry(title = "Blue Period", unread = 12, downloads = 3),
            onClick = {},
        )
    }
}
