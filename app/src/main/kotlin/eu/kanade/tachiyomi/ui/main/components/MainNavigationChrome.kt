package eu.kanade.tachiyomi.ui.main.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.core.designsystem.R as DesignSystemR

const val BOTTOM_NAV_TAG = "bottom_nav"

// J2K's bottom navigation is 68 dp high.
private val BottomBarMinHeight = 60.dp
private val FloatingMinHeight = 56.dp
private val FloatingMargin = 16.dp
private val FloatingShadow = 4.dp
private val BottomBarIndicatorWidth = 64.dp
private val BottomBarIndicatorHeight = 32.dp
private val BottomBarIconSize = 24.dp

// From the middle of the pill to the icon's upper corner.
internal val NavigationBadgeOffset = 14.dp
private val BottomBarLabelMinFontSize = 10.sp
private val BottomBarLabelMaxFontSize = 12.sp

fun bottomNavItemTag(destination: MainDestination): String = "bottom_nav_${destination.name.lowercase()}"

@Suppress("LongParameterList") // The tabs, how they look, their two presses and the modifier.
@Composable
internal fun MainBottomBar(
    destination: MainDestination,
    isNovelTabVisible: Boolean,
    style: BottomBarStyle,
    onDestinationSelect: (MainDestination) -> Unit,
    onLongPress: (MainDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = bottomBarDestinations(isNovelTabVisible = isNovelTabVisible)

    val frame =
        if (style.isFloating) {
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                .padding(horizontal = FloatingMargin, vertical = LocalTachiSpacing.current.small)
        } else {
            modifier.fillMaxWidth()
        }

    val minHeight = if (style.isFloating) FloatingMinHeight else BottomBarMinHeight

    val inner =
        if (style.isFloating) {
            Modifier.padding(horizontal = LocalTachiSpacing.current.small)
        } else {
            Modifier.windowInsetsPadding(NavigationBarDefaults.windowInsets)
        }

    Surface(
        modifier = frame.testTag(BOTTOM_NAV_TAG),
        shape = if (style.isFloating) CircleShape else RectangleShape,
        color = NavigationBarDefaults.containerColor,
        tonalElevation = NavigationBarDefaults.Elevation,
        shadowElevation = if (style.isFloating) FloatingShadow else 0.dp,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(inner)
                    .heightIn(min = minHeight)
                    .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                BottomBarItem(
                    item = item,
                    isSelected = item.isSelected(destination = destination),
                    style = style,
                    onDestinationSelect =
                        item.tap(destination = destination, select = onDestinationSelect, openSheet = onLongPress),
                    onLongPress = onLongPress,
                )
            }
        }
    }
}

private fun bottomBarDestinations(isNovelTabVisible: Boolean): List<BottomDestination> =
    buildList {
        add(BottomDestination.LIBRARY)

        if (isNovelTabVisible) {
            add(BottomDestination.NOVELS)
        }

        add(BottomDestination.RECENTS)
        add(BottomDestination.BROWSE)
    }

// J2K's tap on the Recents or Browse tab already shown opens its sheet.
private fun BottomDestination.tap(
    destination: MainDestination,
    select: (MainDestination) -> Unit,
    openSheet: (MainDestination) -> Unit,
): (MainDestination) -> Unit = if (hasSheet && isSelected(destination)) openSheet else select

private val BottomDestination.hasSheet: Boolean
    get() = this == BottomDestination.RECENTS || this == BottomDestination.BROWSE

private fun BottomDestination.isSelected(destination: MainDestination): Boolean =
    when (this) {
        BottomDestination.LIBRARY -> destination == MainDestination.LIBRARY
        BottomDestination.NOVELS -> destination == MainDestination.NOVELS
        BottomDestination.RECENTS -> destination.isRecents
        BottomDestination.BROWSE -> destination == MainDestination.BROWSE
    }

@Composable
private fun RowScope.BottomBarItem(
    item: BottomDestination,
    isSelected: Boolean,
    style: BottomBarStyle,
    onDestinationSelect: (MainDestination) -> Unit,
    onLongPress: (MainDestination) -> Unit,
) {
    val spacing = LocalTachiSpacing.current
    val colors = NavigationBarItemDefaults.colors()
    val tabName = stringResource(item.labelRes)
    // The press shows on the pill alone; the cell keeps the whole touch target and draws nothing.
    val interactionSource = remember { MutableInteractionSource() }
    val itemModifier =
        Modifier
            .weight(1f)
            .navigationItemPress(
                isSelected = isSelected,
                longPressLabel = longPressLabel(item.destination),
                interactionSource = interactionSource,
                onLongPress = { onLongPress(item.destination) },
                onClick = { onDestinationSelect(item.destination) },
            )

    Column(
        modifier =
            itemModifier
                .testTag(bottomNavItemTag(item.destination))
                .semantics { contentDescription = tabName }
                .padding(horizontal = spacing.extraSmall, vertical = spacing.extraSmall),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            BottomBarIcon(
                item = item,
                isSelected = isSelected,
                colors = colors,
                interactionSource = interactionSource,
            )
            MainNavigationBadge(
                destination = item.destination,
                badges = style.badges,
                modifier = Modifier.align(Alignment.TopCenter).offset(x = NavigationBadgeOffset),
            )
        }

        if (showsNavLabel(navLabels = style.navLabels, isSelected = isSelected)) {
            BottomBarLabel(
                item = item,
                isSelected = isSelected,
                colors = colors,
            )
        }
    }
}

// J2K's `ui_nav_labels`: always, only on the selected item, or never. The tab keeps its name for TalkBack.
internal fun showsNavLabel(
    navLabels: Int,
    isSelected: Boolean,
): Boolean =
    when (navLabels) {
        0 -> true
        1 -> isSelected
        else -> false
    }

@Composable
private fun BottomBarLabel(
    item: BottomDestination,
    isSelected: Boolean,
    colors: NavigationBarItemColors,
) {
    val spacing = LocalTachiSpacing.current

    Text(
        text = stringResource(item.labelRes),
        color = if (isSelected) colors.selectedTextColor else colors.unselectedTextColor,
        style = MaterialTheme.typography.labelMedium,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        autoSize =
            TextAutoSize
                .StepBased(minFontSize = BottomBarLabelMinFontSize, maxFontSize = BottomBarLabelMaxFontSize),
        modifier = Modifier.fillMaxWidth().padding(top = spacing.extraSmall),
    )
}

@Composable
private fun BottomBarIcon(
    item: BottomDestination,
    isSelected: Boolean,
    colors: NavigationBarItemColors,
    interactionSource: MutableInteractionSource,
) {
    // The indicator grows from the middle of the pill, as the Material 3 navigation bar does.
    val indicator =
        animateFloatAsState(
            targetValue = if (isSelected) 1f else 0f,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "bottom bar indicator",
        )
    val growIndicator: GraphicsLayerScope.() -> Unit = {
        scaleX = indicator.value
        alpha = indicator.value.coerceIn(minimumValue = 0f, maximumValue = 1f)
    }

    val tint by animateColorAsState(
        targetValue = if (isSelected) colors.selectedIconColor else colors.unselectedIconColor,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "bottom bar icon tint",
    )

    Box(
        modifier =
            Modifier
                .size(width = BottomBarIndicatorWidth, height = BottomBarIndicatorHeight)
                .clip(CircleShape)
                .indication(interactionSource = interactionSource, indication = ripple()),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .graphicsLayer(growIndicator)
                    .background(color = colors.selectedIndicatorColor, shape = CircleShape),
        )

        BottomBarAnimatedIcon(
            icons = item.icons,
            isSelected = isSelected,
            tint = tint,
            size = BottomBarIconSize,
        )
    }
}

private enum class BottomDestination(
    val destination: MainDestination,
    @StringRes val labelRes: Int,
    val icons: BottomBarIconSet,
) {
    LIBRARY(
        destination = MainDestination.LIBRARY,
        labelRes = R.string.library,
        icons =
            BottomBarIconSet(
                outline = R.drawable.ic_library_outline_24dp,
                filled = R.drawable.ic_library_filled_24dp,
                toFilled = R.drawable.anim_lib_outline_to_filled,
                toOutline = R.drawable.anim_lib_filled_to_outline,
            ),
    ),
    NOVELS(
        destination = MainDestination.NOVELS,
        labelRes = R.string.novels,
        icons =
            BottomBarIconSet(
                outline = DesignSystemR.drawable.ic_novels_outline_24dp,
                filled = DesignSystemR.drawable.ic_novels_filled_24dp,
            ),
    ),
    RECENTS(
        destination = MainDestination.RECENTS_GROUPED,
        labelRes = R.string.recents,
        icons =
            BottomBarIconSet(
                outline = R.drawable.ic_recents_outline_24dp,
                filled = R.drawable.ic_recents_filled_24dp,
                toFilled = R.drawable.anim_recents_outline_to_filled,
                toOutline = R.drawable.anim_recents_filled_to_outline,
            ),
    ),
    BROWSE(
        destination = MainDestination.BROWSE,
        labelRes = R.string.browse,
        icons =
            BottomBarIconSet(
                outline = R.drawable.ic_browse_outline_24dp,
                filled = R.drawable.ic_browse_filled_24dp,
                toFilled = R.drawable.anim_browse_outline_to_filled,
                toOutline = R.drawable.anim_browse_filled_to_outline,
            ),
    ),
}
