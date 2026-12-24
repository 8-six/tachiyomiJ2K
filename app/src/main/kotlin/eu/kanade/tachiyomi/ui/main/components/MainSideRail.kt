package eu.kanade.tachiyomi.ui.main.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.ui.main.MainBadges
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainEvent
import eu.kanade.tachiyomi.ui.main.MainUiState
import eu.kanade.tachiyomi.core.designsystem.R as DesignSystemR

const val SIDE_NAV_TAG = "side_nav"
const val SIDE_RAIL_RECENTS_HEADER_TAG = "side_nav_recents_header"
const val SIDE_RAIL_TOGGLE_TAG = "side_nav_toggle"

internal val SideRailCollapsedWidth = 96.dp
internal val SideRailExpandedWidth = 280.dp
private val RailIndicatorWidth = 64.dp
private val RailIndicatorHeight = 32.dp
private val RailIconSize = 24.dp
private val RailLabelMinFontSize = 10.sp
private val RailLabelMaxFontSize = 14.sp
private val RailCollapsedLabelMinSize = 6.dp
private val RailCollapsedLabelMaxSize = 12.dp
private val RailRecentsViews =
    listOf(
        MainDestination.RECENTS_GROUPED,
        MainDestination.RECENTS_ALL,
        MainDestination.HISTORY,
        MainDestination.UPDATES,
        MainDestination.UPCOMING,
    )

fun sideNavItemTag(destination: MainDestination): String = "side_nav_${destination.name.lowercase()}"

@Suppress("LongParameterList") // The destination, the state, its callbacks, the modifier and the width switch.
@Composable
internal fun MainSideRail(
    destination: MainDestination,
    state: MainUiState,
    onEvent: (MainEvent) -> Unit,
    onDestinationSelect: (MainDestination) -> Unit,
    onRecentsSelect: () -> Unit,
    onLongPress: (MainDestination) -> Unit,
    modifier: Modifier = Modifier,
    canExpand: Boolean = true,
    width: Dp? = null,
) {
    val spacing = LocalTachiSpacing.current
    val isExpanded = state.isSideNavExpanded && canExpand
    val railWidth = width ?: if (isExpanded) SideRailExpandedWidth else SideRailCollapsedWidth

    Surface(
        modifier = modifier.width(railWidth).fillMaxHeight().testTag(SIDE_NAV_TAG),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(railInsets()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // A phone in landscape keeps the narrow rail: the wide one would take a third of the width.
            if (canExpand) SideRailToggle(isExpanded = isExpanded, onEvent = onEvent)
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val minHeight = maxHeight

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = minHeight)
                            .padding(vertical = spacing.small),
                    verticalArrangement =
                        when (state.sideNavIconAlignment) {
                            0 -> Arrangement.Top
                            2 -> Arrangement.Bottom
                            else -> Arrangement.Center
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    RailItems(
                        destination = destination,
                        isNovelTabVisible = state.isNovelTabVisible,
                        style =
                            RailStyle(
                                isExpanded = isExpanded,
                                isLabelShown = state.navLabels != NAV_LABELS_NEVER,
                                badges = state.badges,
                                onLongPress = onLongPress,
                            ),
                        onDestinationSelect = onDestinationSelect,
                        onRecentsSelect = onRecentsSelect,
                    )
                }
            }
        }
    }
}

@Composable
private fun SideRailToggle(
    isExpanded: Boolean,
    onEvent: (MainEvent) -> Unit,
) {
    val spacing = LocalTachiSpacing.current
    val contentDescription =
        stringResource(
            if (isExpanded) R.string.collapse_side_navigation else R.string.expand_side_navigation,
        )
    val iconRes =
        if (isExpanded) R.drawable.ic_side_nav_collapse_24dp else R.drawable.ic_side_nav_expand_24dp

    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.small, vertical = spacing.small),
        contentAlignment = if (isExpanded) Alignment.CenterEnd else Alignment.Center,
    ) {
        TachiTooltip(label = contentDescription) {
            TachiIconButton(
                onClick = { onEvent(MainEvent.SideNavExpandedChanged(isExpanded = !isExpanded)) },
                modifier = Modifier.size(TachiTokens.TouchTarget).testTag(SIDE_RAIL_TOGGLE_TAG),
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = contentDescription,
                )
            }
        }
    }
}

// J2K's `ui_nav_labels` value for no labels; the narrow rail shows the selected label for the other two.
private const val NAV_LABELS_NEVER = 2

/** What every item of the rail shares. */
@Immutable
private data class RailStyle(
    val isExpanded: Boolean,
    val isLabelShown: Boolean,
    val badges: MainBadges,
    val onLongPress: (MainDestination) -> Unit,
)

@Composable
private fun RailItems(
    destination: MainDestination,
    isNovelTabVisible: Boolean,
    style: RailStyle,
    onDestinationSelect: (MainDestination) -> Unit,
    onRecentsSelect: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RailDestinationItem(
            destination = MainDestination.LIBRARY,
            selectedDestination = destination,
            style = style,
            onDestinationSelect = onDestinationSelect,
        )

        if (isNovelTabVisible) {
            RailDestinationItem(
                destination = MainDestination.NOVELS,
                selectedDestination = destination,
                style = style,
                onDestinationSelect = onDestinationSelect,
            )
        }

        // As in J2K, the narrow rail has one Recents item and the expanded one lists its views.
        if (style.isExpanded) {
            RailRecentsHeader()

            RailRecentsViews.forEach { view ->
                RailExpandedItem(
                    destination = view,
                    isSelected = destination == view,
                    style = style,
                    onClick = { onDestinationSelect(view) },
                )
            }
        } else {
            RailCollapsedItem(
                destination = MainDestination.RECENTS_GROUPED,
                isSelected = destination.isRecents,
                style = style,
                onClick = onRecentsSelect,
            )
        }

        listOf(MainDestination.BROWSE, MainDestination.SETTINGS).forEach { item ->
            RailDestinationItem(
                destination = item,
                selectedDestination = destination,
                style = style,
                onDestinationSelect = onDestinationSelect,
            )
        }
    }
}

@Composable
private fun RailRecentsHeader() {
    val spacing = LocalTachiSpacing.current

    Text(
        text = stringResource(R.string.recents),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Clip,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.medium, vertical = spacing.extraSmall)
                .testTag(SIDE_RAIL_RECENTS_HEADER_TAG)
                .semantics { heading() },
    )
}

@Composable
private fun RailDestinationItem(
    destination: MainDestination,
    selectedDestination: MainDestination,
    style: RailStyle,
    onDestinationSelect: (MainDestination) -> Unit,
) {
    val isSelected = selectedDestination == destination
    val onClick = { onDestinationSelect(destination) }

    if (style.isExpanded) {
        RailExpandedItem(
            destination = destination,
            isSelected = isSelected,
            style = style,
            onClick = onClick,
        )
    } else {
        RailCollapsedItem(
            destination = destination,
            isSelected = isSelected,
            style = style,
            onClick = onClick,
        )
    }
}

@Composable
private fun RailExpandedItem(
    destination: MainDestination,
    isSelected: Boolean,
    style: RailStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val colors = NavigationRailItemDefaults.colors()
    val press =
        Modifier.navigationItemPress(
            isSelected = isSelected,
            longPressLabel = longPressLabel(destination),
            onLongPress = { style.onLongPress(destination) },
            onClick = onClick,
        )

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .then(press)
                .testTag(sideNavItemTag(destination))
                .padding(horizontal = spacing.small, vertical = spacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RailIndicator(
            destination = destination,
            isSelected = isSelected,
            badges = style.badges,
            contentDescription = null,
        )
        Text(
            text = stringResource(destination.railLabelRes),
            color = if (isSelected) colors.selectedTextColor else colors.unselectedTextColor,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
            softWrap = true,
            overflow = TextOverflow.Clip,
            autoSize = TextAutoSize.StepBased(minFontSize = RailLabelMinFontSize, maxFontSize = RailLabelMaxFontSize),
            modifier = Modifier.weight(1f).padding(start = spacing.small),
        )
    }
}

@Composable
private fun RailCollapsedItem(
    destination: MainDestination,
    isSelected: Boolean,
    style: RailStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val colors = NavigationRailItemDefaults.colors()
    val press =
        Modifier.navigationItemPress(
            isSelected = isSelected,
            longPressLabel = longPressLabel(destination),
            onLongPress = { style.onLongPress(destination) },
            onClick = onClick,
        )

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .then(press)
                .testTag(sideNavItemTag(destination))
                .padding(horizontal = spacing.extraSmall, vertical = spacing.extraSmall),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The one Recents item stands for every view, so it is not named after the Grouped one.
        val label = stringResource(if (destination.isRecents) R.string.recents else destination.railLabelRes)

        RailIndicator(
            destination = destination,
            isSelected = isSelected,
            badges = style.badges,
            contentDescription = if (isSelected && style.isLabelShown) null else label,
        )

        if (isSelected && style.isLabelShown) {
            Text(
                text = label,
                color = colors.selectedTextColor,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                autoSize = railCollapsedAutoSize(),
                modifier = Modifier.fillMaxWidth().padding(top = spacing.extraSmall),
            )
        }
    }
}

@Composable
private fun RailIndicator(
    destination: MainDestination,
    isSelected: Boolean,
    badges: MainBadges,
    contentDescription: String?,
) {
    val colors = NavigationRailItemDefaults.colors()

    Box {
        Box(
            modifier =
                Modifier
                    .size(width = RailIndicatorWidth, height = RailIndicatorHeight)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.selectedIndicatorColor else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(railDrawableRes(destination = destination, isSelected = isSelected)),
                contentDescription = contentDescription,
                tint = if (isSelected) colors.selectedIconColor else colors.unselectedIconColor,
                modifier = Modifier.size(RailIconSize),
            )
        }

        MainNavigationBadge(
            destination = destination,
            badges = badges,
            modifier = Modifier.align(Alignment.TopCenter).offset(x = NavigationBadgeOffset),
        )
    }
}

@get:StringRes
private val MainDestination.railLabelRes: Int
    get() =
        when (this) {
            MainDestination.LIBRARY -> R.string.library
            MainDestination.NOVELS -> R.string.novels
            MainDestination.RECENTS_GROUPED -> R.string.grouped
            MainDestination.RECENTS_ALL -> R.string.all
            MainDestination.HISTORY -> R.string.history
            MainDestination.UPDATES -> R.string.updates
            MainDestination.UPCOMING -> R.string.upcoming
            MainDestination.BROWSE -> R.string.browse
            MainDestination.SETTINGS -> R.string.settings
        }

@DrawableRes
private fun railDrawableRes(
    destination: MainDestination,
    isSelected: Boolean,
): Int =
    when (destination) {
        MainDestination.LIBRARY -> {
            if (isSelected) R.drawable.ic_library_filled_24dp else R.drawable.ic_library_outline_24dp
        }

        MainDestination.NOVELS -> {
            if (isSelected) {
                DesignSystemR.drawable.ic_novels_filled_24dp
            } else {
                DesignSystemR.drawable.ic_novels_outline_24dp
            }
        }

        MainDestination.RECENTS_GROUPED -> {
            if (isSelected) R.drawable.ic_recents_filled_24dp else R.drawable.ic_recents_outline_24dp
        }

        // The recents views sit side by side in the rail, so each needs an icon of its own.
        MainDestination.RECENTS_ALL -> {
            R.drawable.ic_history_24dp
        }

        MainDestination.UPDATES -> {
            R.drawable.ic_updates_24dp
        }

        MainDestination.UPCOMING -> {
            R.drawable.ic_upcoming_24dp
        }

        MainDestination.HISTORY -> {
            R.drawable.ic_history_24dp
        }

        MainDestination.BROWSE -> {
            if (isSelected) R.drawable.ic_browse_filled_24dp else R.drawable.ic_browse_outline_24dp
        }

        MainDestination.SETTINGS -> {
            R.drawable.ic_settings_24dp
        }
    }

// The narrow rail's labels size in dp, not sp, so a large font scale shrinks them to the rail instead of clipping them.
@ReadOnlyComposable
@Composable
private fun railCollapsedAutoSize(): TextAutoSize {
    val density = LocalDensity.current

    return with(density) {
        TextAutoSize
            .StepBased(minFontSize = RailCollapsedLabelMinSize.toSp(), maxFontSize = RailCollapsedLabelMaxSize.toSp())
    }
}

// As the bottom bar's: the rail keeps the system bars' room while the reader has them away.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun railInsets(): WindowInsets =
    NavigationRailDefaults.windowInsets.union(
        WindowInsets.systemBarsIgnoringVisibility.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
    )
