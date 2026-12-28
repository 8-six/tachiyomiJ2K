package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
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
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiIconToggleButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.isArrowDown

private const val COLLAPSED_ROTATION = -90f
private const val FULL_TURN = 360f
private const val HALF_TURN = 180f
private const val UNSELECTED_SCALE = 0.85f
private const val SPIN_MILLIS = 1000

private val StartPadding = 4.dp
private val HeaderMinHeight = 48.dp
private val ArrowBox = 40.dp
private val CountHorizontalPadding = 8.dp
private val CountVerticalPadding = 2.dp
private val ArrowSpacing = 6.dp
private val SortPadding = 8.dp

/**
 * The J2K category header: a collapse arrow, the category title, its item count and, when
 * [onSortClick] is set, the sort at the end. A tap on the row folds the section when
 * [onToggleCollapse] is set; a long press edits categories when [onTitleLongClick] is set. Dynamic
 * "All" sections have neither. While entries are picked, J2K's circle takes the sort's place when
 * [onSelectClick] is set and picks the whole section. J2K's refresh button follows the sort when
 * [onUpdateClick] is set, and updates the section.
 */
@Suppress("LongParameterList") // Section, display flag and the header actions are separate inputs.
@Composable
internal fun LibrarySectionHeader(
    section: LibrarySection,
    modifier: Modifier = Modifier,
    isItemCountShown: Boolean = false,
    onToggleCollapse: (() -> Unit)? = null,
    onTitleLongClick: (() -> Unit)? = null,
    onSortClick: (() -> Unit)? = null,
    onSelectClick: (() -> Unit)? = null,
    isSelected: Boolean = false,
    onUpdateClick: (() -> Unit)? = null,
    isUpdating: Boolean = false,
    /** The tap opens a category picker, so the row has no folded state to announce. */
    isPicker: Boolean = false,
    titleTip: EditCategoryTip? = null,
) {
    val title = librarySectionHeaderTitle(section.key, section.title)
    val rotation = collapseArrowRotation(isCollapsed = section.isCollapsed)
    val toggle =
        Modifier.sectionToggle(
            isCollapsed = section.isCollapsed,
            onToggleCollapse = onToggleCollapse,
            onTitleLongClick = onTitleLongClick,
            isPicker = isPicker,
        )

    Row(
        modifier =
            modifier
                .padding(top = LocalTachiSpacing.current.small, bottom = LocalTachiSpacing.current.extraSmall)
                .clip(MaterialTheme.shapes.medium)
                .then(toggle)
                .heightIn(min = HeaderMinHeight)
                .padding(horizontal = scaled(StartPadding))
                .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(scaled(ArrowSpacing)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onToggleCollapse != null) {
            Box(modifier = Modifier.size(ArrowBox), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(TachiTokens.Icon).rotate(rotation),
                )
            }
        } else {
            Spacer(modifier = Modifier.size(width = 0.dp, height = TachiTokens.Icon))
        }

        LibraryEditCategoryTip(tip = titleTip, modifier = Modifier.weight(1f)) {
            SectionTitle(
                title = title,
                itemCount = section.itemCount.takeIf { isItemCountShown },
                onClick = onSelectClick,
            )
        }

        if (onSelectClick != null) {
            SectionSelectButton(isSelected = isSelected, onClick = onSelectClick)
        } else {
            SectionEndButtons(
                section = section,
                title = title,
                onSortClick = onSortClick,
                onUpdateClick = onUpdateClick,
                isUpdating = isUpdating,
            )
        }
    }
}

@Composable
private fun Modifier.sectionToggle(
    isCollapsed: Boolean,
    onToggleCollapse: (() -> Unit)?,
    onTitleLongClick: (() -> Unit)?,
    isPicker: Boolean,
): Modifier {
    if (onToggleCollapse == null) return this

    val stateText =
        stringResource(if (isCollapsed) R.string.library_section_collapsed else R.string.library_section_expanded)
    val longClickLabel = stringResource(R.string.library_edit_categories)

    val pickLabel = stringResource(R.string.library_categories)
    val state = if (isPicker) Modifier else Modifier.semantics { stateDescription = stateText }

    return then(state)
        .combinedClickable(
            onClickLabel = pickLabel.takeIf { isPicker },
            onClick = onToggleCollapse,
            onLongClick = onTitleLongClick,
            onLongClickLabel = longClickLabel.takeIf { onTitleLongClick != null },
        )
}

// The sort, then J2K's refresh, both of which give way to the selection circle.
@Composable
private fun SectionEndButtons(
    section: LibrarySection,
    title: String,
    onSortClick: (() -> Unit)?,
    onUpdateClick: (() -> Unit)?,
    isUpdating: Boolean,
) {
    if (onSortClick != null) {
        SectionSortButton(sorting = section.sorting, isDynamic = section.isDynamic(), onClick = onSortClick)
    }

    if (onUpdateClick != null) {
        SectionUpdateButton(title = title, onClick = onUpdateClick, isUpdating = isUpdating)
    }
}

@Composable
private fun SectionUpdateButton(
    title: String,
    onClick: () -> Unit,
    isUpdating: Boolean,
) {
    // The icon turns while this section's update runs, and the button waits until it is done.
    val angle = if (isUpdating && !LocalReduceMotion.current) rememberSpinAngle() else null

    TachiTooltip(label = stringResource(R.string.library_update_section, title)) {
        TachiIconButton(onClick = onClick, enabled = !isUpdating, modifier = Modifier.size(TachiTokens.TouchTarget)) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = stringResource(R.string.library_update_section, title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(TachiTokens.Icon).graphicsLayer { rotationZ = angle?.value ?: 0f },
            )
        }
    }
}

@Composable
private fun rememberSpinAngle(): State<Float> =
    rememberInfiniteTransition(label = "refresh spin").animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN,
        animationSpec = infiniteRepeatable(tween(durationMillis = SPIN_MILLIS, easing = LinearEasing)),
        label = "refresh angle",
    )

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

// The title keeps its item count beside it and gives way to the sort label when space runs out.
@Composable
private fun SectionTitle(
    title: String,
    itemCount: Int?,
    modifier: Modifier = Modifier,
    /** While picking, J2K's title picks the section and the rest of the row still folds it. */
    onClick: (() -> Unit)? = null,
) {
    val picks =
        if (onClick == null) {
            Modifier
        } else {
            Modifier.heightIn(min = TachiTokens.TouchTarget).clickable(onClick = onClick).wrapContentHeight()
        }

    Row(
        modifier = modifier.then(picks),
        horizontalArrangement = Arrangement.spacedBy(scaled(ArrowSpacing)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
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
                        .padding(horizontal = scaled(CountHorizontalPadding), vertical = CountVerticalPadding),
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
                .clip(MaterialTheme.shapes.medium)
                .clickable(role = Role.Button, onClick = onClick)
                .then(semantics)
                .padding(horizontal = scaled(SortPadding)),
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

@Composable
private fun collapseArrowRotation(isCollapsed: Boolean): Float {
    val rotation by animateFloatAsState(
        targetValue = if (isCollapsed) COLLAPSED_ROTATION else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "collapse arrow",
    )

    return rotation
}
