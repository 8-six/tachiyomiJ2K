package eu.kanade.tachiyomi.feature.library.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPages
import eu.kanade.tachiyomi.core.ui.components.TachiMenuTitle
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryFilterGroup
import eu.kanade.tachiyomi.feature.library.state.LibraryTracker
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.NO_FILTER_CHOICE
import eu.kanade.tachiyomi.core.ui.R as UiR

const val LIBRARY_FILTER_MENU_TAG = "library_filter_menu"

private val ButtonShapeSize = 40.dp

/** What the filter menu offers for the library as it is now. */
@Immutable
internal data class LibraryFilterChoices(
    val filter: LibraryFilter = LibraryFilter(),
    val seriesTypes: List<SeriesType> = emptyList(),
    val trackers: List<LibraryTracker> = emptyList(),
) {
    // A menu with one series type would not narrow anything. One that is on stays, so it can be turned off.
    val shownTypes: List<SeriesType>
        get() = seriesTypes.takeIf { types -> types.size > 1 } ?: listOfNotNull(filter.seriesType)

    val isTrackingShown: Boolean
        get() = trackers.isNotEmpty() || filter.tracked != FilterState.IGNORE

    val hasOthers: Boolean
        get() = shownTypes.isNotEmpty() || trackers.size > 1
}

internal fun LibraryUiState.filterChoices(): LibraryFilterChoices =
    LibraryFilterChoices(filter = filter, seriesTypes = filterOptions.seriesTypes, trackers = trackers)

/** The filters, from an icon of the search card that stands on a shape while one is on. A long press clears them. */
@Composable
internal fun LibraryFilterButton(
    choices: LibraryFilterChoices,
    onFilterChange: (LibraryFilter) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val isActive = choices.filter.isActive

    Box(modifier = modifier) {
        FilterIcon(
            isActive = isActive,
            onClick = { isOpen = true },
            onLongClick = onReset.takeIf { isActive },
        )

        if (isOpen) {
            TachiDropdownMenu(
                expanded = true,
                onDismissRequest = { isOpen = false },
                modifier = Modifier.testTag(LIBRARY_FILTER_MENU_TAG),
            ) {
                FilterItems(choices = choices, onFilterChange = onFilterChange, onReset = {
                    isOpen = false
                    onReset()
                })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FilterIcon(
    isActive: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(UiR.string.ui_filter)
    val clearLabel = stringResource(R.string.library_clear_filters)
    val motion = MaterialTheme.motionScheme
    val ground by animateColorAsState(
        targetValue = if (isActive) colors.primary else colors.primary.copy(alpha = 0f),
        animationSpec = motion.fastEffectsSpec(),
        label = "filter ground",
    )

    TachiTooltip(label = label, isEnabled = onLongClick == null) {
        Box(
            modifier =
                Modifier
                    .size(TachiTokens.TouchTarget)
                    .clip(CircleShape)
                    .semantics { selected = isActive }
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                        onLongClickLabel = clearLabel.takeIf { onLongClick != null },
                        role = Role.Button,
                        onClickLabel = label,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier.size(ButtonShapeSize).background(ground, MaterialShapes.Cookie9Sided.toShape()),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_filter_list_24dp),
                    contentDescription = label,
                    tint = if (isActive) colors.onPrimary else colors.onSurfaceVariant,
                    modifier = Modifier.size(TachiTokens.Icon),
                )
            }
        }
    }
}

@Composable
private fun FilterItems(
    choices: LibraryFilterChoices,
    onFilterChange: (LibraryFilter) -> Unit,
    onReset: () -> Unit,
) {
    var isOnOthers by remember { mutableStateOf(false) }

    TachiMenuPages(page = isOnOthers) { isShowingOthers ->
        if (isShowingOthers) {
            TachiMenuTitle(title = stringResource(UiR.string.ui_more), onBack = { isOnOthers = false })
            OtherFilters(choices = choices, onFilterChange = onFilterChange)
        } else {
            KindFilters(filter = choices.filter, onFilterChange = onFilterChange)
            TachiMenuDivider()
            StateFilters(choices = choices, onFilterChange = onFilterChange)

            if (choices.hasOthers) {
                LibraryMenuPageItem(
                    label = stringResource(UiR.string.ui_more),
                    icon = R.drawable.ic_filter_list_24dp,
                    onClick = { isOnOthers = true },
                )
            }

            if (choices.filter.isActive) {
                TachiMenuDivider()
                TachiMenuItem(
                    text = { Text(text = stringResource(UiR.string.ui_clear)) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Close, contentDescription = null) },
                    onClick = onReset,
                )
            }
        }
    }
}

@Composable
private fun KindFilters(
    filter: LibraryFilter,
    onFilterChange: (LibraryFilter) -> Unit,
) {
    MediaKind.entries.forEach { kind ->
        FilterItem(
            label = stringResource(kind.pluralLabel()),
            icon = if (kind == MediaKind.NOVEL) UiR.drawable.ic_book_24dp else R.drawable.ic_library_books_24dp,
            isOn = filter.mediaKind == kind,
            onClick = { onFilterChange(filter.copy(mediaKind = kind.takeUnless { filter.mediaKind == kind })) },
        )
    }
}

@Composable
private fun StateFilters(
    choices: LibraryFilterChoices,
    onFilterChange: (LibraryFilter) -> Unit,
) {
    val filter = choices.filter

    MenuGroups.filter { group -> group != LibraryFilterGroup.TRACKED || choices.isTrackingShown }.forEach { group ->
        val isInverted = group.isInvertedIn(filter)

        FilterItem(
            label = stringResource(group.labelRes(group.shownChoiceIn(filter))),
            icon = group.iconRes(),
            isOn = group.choiceIn(filter) != NO_FILTER_CHOICE,
            isInverted = isInverted,
            onClick = { onFilterChange(group.next(filter)) },
        )
    }
}

private val MenuGroups =
    listOf(
        LibraryFilterGroup.UNREAD,
        LibraryFilterGroup.UNREAD_PROGRESS,
        LibraryFilterGroup.DOWNLOADED,
        LibraryFilterGroup.COMPLETED,
        LibraryFilterGroup.BOOKMARKED,
        LibraryFilterGroup.TRACKED,
    )

@Composable
private fun OtherFilters(
    choices: LibraryFilterChoices,
    onFilterChange: (LibraryFilter) -> Unit,
) {
    val filter = choices.filter

    choices.shownTypes.forEach { type ->
        FilterItem(
            label = stringResource(seriesTypeLabel(type)),
            icon = R.drawable.ic_style_24dp,
            isOn = filter.seriesType == type,
            onClick = { onFilterChange(filter.copy(seriesType = type.takeUnless { filter.seriesType == type })) },
        )
    }

    if (choices.trackers.size > 1) {
        if (choices.shownTypes.isNotEmpty()) TachiMenuDivider()

        choices.trackers.forEach { tracker ->
            val isOn = filter.trackerId == tracker.id && filter.tracked != FilterState.IGNORE

            FilterItem(
                label = tracker.name,
                icon = R.drawable.ic_sync_24dp,
                isOn = isOn,
                onClick = { onFilterChange(filter.togglingTracker(tracker.id, isOn = isOn)) },
            )
        }
    }
}

private fun LibraryFilter.togglingTracker(
    trackerId: Long,
    isOn: Boolean,
): LibraryFilter =
    if (isOn) {
        copy(trackerId = null, tracked = FilterState.IGNORE)
    } else {
        copy(trackerId = trackerId, tracked = FilterState.INCLUDE)
    }

@Composable
private fun FilterItem(
    label: String,
    @DrawableRes icon: Int,
    isOn: Boolean,
    onClick: () -> Unit,
    isInverted: Boolean = false,
) {
    LibraryMenuItem(
        label = label,
        icon = icon,
        onClick = onClick,
        isSelected = isOn,
        trailingIcon =
            if (isOn) {
                {
                    Icon(
                        imageVector = if (isInverted) Icons.Default.Close else Icons.Default.Check,
                        contentDescription = null,
                    )
                }
            } else {
                null
            },
    )
}

private fun LibraryFilterGroup.iconRes(): Int =
    when (this) {
        LibraryFilterGroup.UNREAD -> R.drawable.ic_eye_off_outline_24dp
        LibraryFilterGroup.UNREAD_PROGRESS -> R.drawable.ic_progress_clock_24dp
        LibraryFilterGroup.DOWNLOADED -> R.drawable.ic_file_download_24dp
        LibraryFilterGroup.COMPLETED -> R.drawable.ic_done_all_24dp
        LibraryFilterGroup.BOOKMARKED -> R.drawable.ic_bookmark_outline_24dp
        LibraryFilterGroup.TRACKED -> R.drawable.ic_sync_24dp
    }
