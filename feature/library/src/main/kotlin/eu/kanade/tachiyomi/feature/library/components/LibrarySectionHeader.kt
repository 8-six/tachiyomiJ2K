package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibrarySection

private const val COLLAPSED_ROTATION = -90f

private val TopPadding = 12.dp
private val BottomPadding = 4.dp
private val StartPadding = 8.dp
private val HeaderMinHeight = 56.dp
private val CountHorizontalPadding = 8.dp
private val CountVerticalPadding = 2.dp
private val ArrowSpacing = 6.dp
private val SortPadding = 8.dp

/**
 * The J2K category header: a collapse arrow, the category title, its item count and, when
 * [onSortClick] is set, the sort at the end. A tap on the row folds the section when
 * [onToggleCollapse] is set; dynamic "All" sections have none. While entries are picked, J2K's
 * circle takes the sort's place when [onSelectClick] is set and picks the whole section. J2K's refresh
 * button follows the sort when [onUpdateClick] is set, and updates the section.
 */
@Suppress("LongParameterList") // Section, display flag and the four header actions are separate inputs.
@Composable
internal fun LibrarySectionHeader(
    section: LibrarySection,
    modifier: Modifier = Modifier,
    isItemCountShown: Boolean = false,
    onToggleCollapse: (() -> Unit)? = null,
    onSortClick: (() -> Unit)? = null,
    onSelectClick: (() -> Unit)? = null,
    isSelected: Boolean = false,
    onUpdateClick: (() -> Unit)? = null,
) {
    val title = librarySectionTitle(section.key, section.title)
    val stateText =
        stringResource(
            if (section.isCollapsed) R.string.library_section_collapsed else R.string.library_section_expanded,
        )
    val rotation by animateFloatAsState(
        targetValue = if (section.isCollapsed) COLLAPSED_ROTATION else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "collapse arrow",
    )
    val containerColor = sectionContainerColor(isCollapsed = section.isCollapsed)
    val toggle =
        if (onToggleCollapse != null) {
            Modifier
                .clickable(onClick = onToggleCollapse)
                .semantics { stateDescription = stateText }
        } else {
            Modifier
        }

    Row(
        modifier =
            modifier
                .padding(top = TopPadding, bottom = BottomPadding)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(containerColor)
                .then(toggle)
                .heightIn(min = HeaderMinHeight)
                .padding(horizontal = StartPadding)
                .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(ArrowSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onToggleCollapse != null) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(TachiTokens.Icon).rotate(rotation),
            )
        } else {
            Spacer(modifier = Modifier.size(width = 0.dp, height = TachiTokens.Icon))
        }

        SectionTitle(
            title = title,
            itemCount = section.itemCount.takeIf { isItemCountShown },
            modifier = Modifier.weight(1f),
        )

        if (onSelectClick != null) {
            SectionSelectButton(isSelected = isSelected, onClick = onSelectClick)
        } else {
            SectionEndButtons(
                section = section,
                title = title,
                onSortClick = onSortClick,
                onUpdateClick = onUpdateClick,
            )
        }
    }
}

// The sort, then J2K's refresh, both of which give way to the selection circle.
@Composable
private fun SectionEndButtons(
    section: LibrarySection,
    title: String,
    onSortClick: (() -> Unit)?,
    onUpdateClick: (() -> Unit)?,
) {
    if (onSortClick != null) {
        SectionSortButton(sorting = section.sorting, isDynamic = section.isDynamic(), onClick = onSortClick)
    }

    if (onUpdateClick != null) {
        SectionUpdateButton(title = title, onClick = onUpdateClick)
    }
}

@Composable
private fun SectionUpdateButton(
    title: String,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(TachiTokens.TouchTarget)) {
        Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = stringResource(R.string.library_update_section, title),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(TachiTokens.Icon),
        )
    }
}

// J2K's circle: filled in the primary color once every entry of the section is picked.
@Composable
private fun SectionSelectButton(
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    IconToggleButton(
        checked = isSelected,
        onCheckedChange = { onClick() },
        modifier = Modifier.size(TachiTokens.TouchTarget),
    ) {
        Icon(
            painter =
                painterResource(
                    if (isSelected) R.drawable.ic_check_circle_24dp else R.drawable.ic_radio_button_unchecked_24dp,
                ),
            contentDescription = stringResource(R.string.library_select_section),
            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(TachiTokens.Icon),
        )
    }
}

// The title keeps its item count beside it and gives way to the sort label when space runs out.
@Composable
private fun SectionTitle(
    title: String,
    itemCount: Int?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ArrowSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(weight = 1f, fill = false),
        )

        if (itemCount != null) {
            Text(
                text = itemCount.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                modifier =
                    Modifier
                        .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                        .padding(horizontal = CountHorizontalPadding, vertical = CountVerticalPadding),
            )
        }
    }
}

// J2K's sort label: the sort's name and its direction arrow, which reads as "Title, Ascending".
@Composable
private fun SectionSortButton(
    sorting: LibrarySorting,
    isDynamic: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(sorting.sort.labelRes(isDynamic))
    val direction = librarySortDirection(sorting)
    val description = if (direction != null) "$label, $direction" else label
    val semantics =
        Modifier.clearAndSetSemantics {
            contentDescription = description
            role = Role.Button
        }

    Row(
        modifier =
            Modifier
                .heightIn(min = TachiTokens.TouchTarget)
                .clip(MaterialTheme.shapes.extraLarge)
                .clickable(role = Role.Button, onClick = onClick)
                .then(semantics)
                .padding(horizontal = SortPadding),
        horizontalArrangement = Arrangement.spacedBy(ArrowSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Icon(
            painter = painterResource(librarySortStateIcon(sorting, fallback = R.drawable.ic_sort_24dp)),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(TachiTokens.Icon),
        )
    }
}

// Dynamic groups sort by category where categories sort by hand, as in J2K.
private fun LibrarySection.isDynamic(): Boolean = key !is LibraryGroupKey.Category && key != LibraryGroupKey.All

@Preview(widthDp = 360)
@Composable
private fun LibrarySectionHeaderPreview() {
    TachiTheme(dynamicColor = false) {
        LibrarySectionHeader(
            section =
                LibrarySection(
                    key = LibraryGroupKey.Category(LibraryCategory(id = 1L, name = "Reading", order = 0)),
                    title = "Reading",
                    itemCount = 12,
                ),
            isItemCountShown = true,
            onToggleCollapse = {},
            onSortClick = {},
            onUpdateClick = {},
        )
    }
}

// A folded section dims to a flatter container, so the fold reads before the items go.
@Composable
private fun sectionContainerColor(isCollapsed: Boolean): Color {
    val colors = MaterialTheme.colorScheme
    val color by animateColorAsState(
        targetValue = if (isCollapsed) colors.surfaceContainer else colors.surfaceContainerLow,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "header container",
    )

    return color
}
