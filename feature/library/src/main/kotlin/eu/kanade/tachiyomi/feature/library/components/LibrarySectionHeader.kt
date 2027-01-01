package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconToggleButton
import eu.kanade.tachiyomi.core.ui.components.TachiSwap
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.isArrowDown

private const val COLLAPSED_ROTATION = -90f
private const val HALF_TURN = 180f
private const val UNSELECTED_SCALE = 0.85f

private val HeaderMinHeight = 48.dp
private val ArrowSpacing = 6.dp

// The arrow and the sort stand as far from the two ends of the header.
private val EndPadding = 8.dp

/**
 * The header of a category: a collapse arrow, its title and, at the end, its sort. A tap folds the category when
 * [onToggleCollapse] is set, and a long press anywhere but on the sort updates it when [onUpdate] is. While works are
 * picked a circle that picks the whole category takes the place of the sort.
 */
@Suppress("LongParameterList") // The section and the header actions are separate inputs.
@Composable
internal fun LibrarySectionHeader(
    section: LibrarySection,
    modifier: Modifier = Modifier,
    onToggleCollapse: (() -> Unit)? = null,
    onUpdate: (() -> Unit)? = null,
    onSortClick: (() -> Unit)? = null,
    onSelectClick: (() -> Unit)? = null,
    isSelected: Boolean = false,
    /** The tap opens a category picker, so the row has no folded state to announce. */
    isPicker: Boolean = false,
    /** The menus that open from the title and from the sort. */
    titleMenu: @Composable () -> Unit = {},
    sortMenu: @Composable () -> Unit = {},
) {
    val title = librarySectionHeaderTitle(section.key, section.title)
    val rotation = collapseArrowRotation(isCollapsed = section.isCollapsed)
    val toggle =
        Modifier.sectionToggle(
            section = section,
            onToggleCollapse = onToggleCollapse,
            onUpdate = onUpdate,
            isPicker = isPicker,
        )

    Row(
        modifier =
            modifier
                .padding(top = LocalTachiSpacing.current.small, bottom = LocalTachiSpacing.current.extraSmall)
                .clip(MaterialTheme.shapes.medium)
                .then(toggle)
                .heightIn(min = HeaderMinHeight)
                .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(scaled(ArrowSpacing)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onToggleCollapse != null) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier =
                    Modifier
                        .padding(start = scaled(EndPadding))
                        .size(TachiTokens.Icon)
                        .rotate(rotation),
            )
        } else {
            Spacer(modifier = Modifier.size(width = 0.dp, height = TachiTokens.Icon))
        }

        Box(modifier = Modifier.weight(1f)) {
            SectionTitle(title = title, onClick = onSelectClick)
            titleMenu()
        }

        if (onSelectClick != null || onSortClick != null) {
            // The one that leaves has lost its action.
            TachiSwap(target = onSelectClick != null) { isPicking ->
                if (isPicking) {
                    SectionSelectButton(isSelected = isSelected, onClick = { onSelectClick?.invoke() })
                } else {
                    Box {
                        SectionSortButton(
                            sorting = section.sorting,
                            isDynamic = section.isDynamic(),
                            onClick = { onSortClick?.invoke() },
                        )
                        sortMenu()
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.sectionToggle(
    section: LibrarySection,
    onToggleCollapse: (() -> Unit)?,
    onUpdate: (() -> Unit)?,
    isPicker: Boolean,
): Modifier {
    if (onToggleCollapse == null) return this

    val stateText =
        stringResource(
            if (section.isCollapsed) R.string.library_section_collapsed else R.string.library_section_expanded,
        )
    val updateLabel =
        stringResource(R.string.library_update_section, librarySectionTitle(section.key, section.title))
    val pickLabel = stringResource(R.string.library_categories)
    val state = if (isPicker) Modifier else Modifier.semantics { stateDescription = stateText }

    return then(state)
        .combinedClickable(
            onClickLabel = pickLabel.takeIf { isPicker },
            onClick = onToggleCollapse,
            onLongClick = onUpdate,
            onLongClickLabel = updateLabel.takeIf { onUpdate != null },
        )
}

// J2K's circle: filled in the primary color once every entry of the section is picked.
@Composable
private fun SectionSelectButton(
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    TachiTooltip(label = stringResource(R.string.library_select_section)) {
        TachiIconToggleButton(
            checked = isSelected,
            onCheckedChange = { onClick() },
            modifier = Modifier.size(TachiTokens.TouchTarget),
        ) {
            val scale by animateFloatAsState(
                targetValue = if (isSelected) 1f else UNSELECTED_SCALE,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "select circle",
            )

            Icon(
                painter =
                    painterResource(
                        if (isSelected) R.drawable.ic_check_circle_24dp else R.drawable.ic_radio_button_unchecked_24dp,
                    ),
                contentDescription = stringResource(R.string.library_select_section),
                tint =
                    if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                modifier =
                    Modifier.size(TachiTokens.Icon).graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    /** While picking, J2K's title picks the section and the rest of the row still folds it. */
    onClick: (() -> Unit)?,
) {
    val picks =
        if (onClick == null) {
            Modifier
        } else {
            Modifier.heightIn(min = TachiTokens.TouchTarget).clickable(onClick = onClick).wrapContentHeight()
        }

    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = picks,
    )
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
                .clip(MaterialTheme.shapes.medium)
                .clickable(role = Role.Button, onClick = onClick)
                .then(semantics)
                .padding(horizontal = scaled(EndPadding)),
        horizontalArrangement = Arrangement.spacedBy(scaled(ArrowSpacing)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        // One arrow turns half a turn between the two directions; drag and drop keeps its own icon.
        val isArrow = sorting.sort != LibrarySort.DRAG_AND_DROP
        val turn by animateFloatAsState(
            targetValue = if (sorting.isArrowDown) 0f else HALF_TURN,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "sort arrow",
        )

        Icon(
            painter =
                painterResource(if (isArrow) R.drawable.ic_arrow_downward_24dp else R.drawable.ic_sort_24dp),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(TachiTokens.Icon).graphicsLayer { rotationZ = if (isArrow) turn else 0f },
        )
    }
}

// Dynamic groups sort by category where categories sort by hand, as in J2K.
internal fun LibrarySection.isDynamic(): Boolean = key !is LibraryGroupKey.Category && key != LibraryGroupKey.All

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
            onToggleCollapse = {},
            onSortClick = {},
        )
    }
}

@Composable
private fun collapseArrowRotation(isCollapsed: Boolean): Float {
    val rotation by animateFloatAsState(
        targetValue = if (isCollapsed) COLLAPSED_ROTATION else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "collapse arrow",
    )

    return rotation
}
