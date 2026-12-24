package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem

private val CoverSize = 40.dp
private val MinHeight = 56.dp
private val HorizontalPadding = 8.dp
private val TextSpacing = 12.dp

// A list row spends three quarters of the density's small step above and below its content.
private const val LIST_VERTICAL_SHARE = 0.75f
private val TitleSize = 16.sp
private const val TITLE_LINES = 2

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
    coverOrigin: String? = null,
) {
    val resources = LocalResources.current
    val author = entry.authorText()
    val frame =
        if (isSelected) Modifier.background(MaterialTheme.colorScheme.secondaryContainer) else Modifier

    val spacing = LocalTachiSpacing.current
    val rowPadding =
        PaddingValues(
            horizontal = spacing.scaled(HorizontalPadding),
            vertical = spacing.small * LIST_VERTICAL_SHARE,
        )

    Row(
        modifier =
            modifier
                .heightIn(min = spacing.scaled(MinHeight).coerceAtLeast(TachiTokens.TouchTarget))
                .then(frame)
                .touchesLibraryCover(key = entry.key, origin = coverOrigin)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(rowPadding)
                .clearAndSetSemantics {
                    contentDescription = libraryEntryDescription(entry, resources)
                    role = Role.Button
                    selected = isSelected
                },
        horizontalArrangement = Arrangement.spacedBy(spacing.scaled(TextSpacing)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LibraryCover(
            entry = entry,
            shape = MaterialTheme.shapes.small,
            isOutlined = isOutlined || isSelected,
            isBehindTitleShown = false,
            isBadgeShown = false,
            isSourceBadgeShown = isSourceBadgeShown,
            isSelected = isSelected,
            coverOrigin = coverOrigin,
            modifier = Modifier.size(CoverSize),
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = TitleSize),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = TITLE_LINES,
                overflow = TextOverflow.Ellipsis,
            )

            if (author != null) {
                Text(
                    text = author,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        LibraryCoverBadge(badge = entry.badge)
    }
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
