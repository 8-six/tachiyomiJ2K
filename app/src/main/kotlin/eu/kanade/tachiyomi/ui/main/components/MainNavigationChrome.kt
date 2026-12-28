package eu.kanade.tachiyomi.ui.main.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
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
                .windowInsetsPadding(barInsets())
                .padding(horizontal = scaled(FloatingMargin), vertical = LocalTachiSpacing.current.small)
        } else {
            modifier.fillMaxWidth()
        }

    val minHeight = if (style.isFloating) FloatingMinHeight else BottomBarMinHeight

    val inner =
        if (style.isFloating) {
            Modifier.padding(horizontal = LocalTachiSpacing.current.small)
        } else {
            Modifier.windowInsetsPadding(barInsets())
        }

    Surface(
        modifier = frame.testTag(BOTTOM_NAV_TAG),
        shape = if (style.isFloating) MaterialTheme.shapes.extraLarge else RectangleShape,
        color = NavigationBarDefaults.containerColor,
        tonalElevation = NavigationBarDefaults.Elevation,
        shadowElevation = if (style.isFloating) FloatingShadow else 0.dp,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().then(inner)) {
            val labelStyle = rememberLabelStyle(items = items, itemWidth = maxWidth / items.size)

            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = minHeight).selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    // The Novels tab comes and goes, and an item without a key would keep the icon of its place.
                    key(item) {
                        BottomBarItem(
                            item = item,
                            isSelected = item.isSelected(destination = destination),
                            style = style,
                            labelStyle = labelStyle,
                            onDestinationSelect = onDestinationSelect,
                            onLongPress = onLongPress,
                        )
                    }
                }
            }
        }
    }
}

// The one size at which every name fits in its tab, so a large font cuts none and all match.
@Suppress("UnstableCollections") // The tabs change only when the Novels one comes or goes.
@Composable
private fun rememberLabelStyle(
    items: List<BottomDestination>,
    itemWidth: Dp,
): TextStyle {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelMedium.copy(fontSize = BottomBarLabelMaxFontSize)
    val names = items.map { item -> stringResource(item.labelRes) }
    val room = with(LocalDensity.current) { (itemWidth - LocalTachiSpacing.current.extraSmall * 2).toPx() }

    return remember(measurer, style, names, room) {
        val widest = names.maxOf { name -> measurer.measure(text = name, style = style, maxLines = 1).size.width }
        val share = (room / widest).coerceAtMost(1f)

        style.copy(fontSize = style.fontSize * share, letterSpacing = style.letterSpacing * share)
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
        add(BottomDestination.EXTENSIONS)
    }

private fun BottomDestination.isSelected(destination: MainDestination): Boolean =
    when (this) {
        BottomDestination.LIBRARY -> destination == MainDestination.LIBRARY
        BottomDestination.NOVELS -> destination == MainDestination.NOVELS
        BottomDestination.RECENTS -> destination == MainDestination.RECENTS
        BottomDestination.BROWSE -> destination == MainDestination.BROWSE
        BottomDestination.EXTENSIONS -> destination == MainDestination.EXTENSIONS
    }

@Suppress("LongParameterList") // The tab, how it and its name look, and its two presses.
@Composable
private fun RowScope.BottomBarItem(
    item: BottomDestination,
    isSelected: Boolean,
    style: BottomBarStyle,
    labelStyle: TextStyle,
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
                style = labelStyle,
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
    style: TextStyle,
) {
    val spacing = LocalTachiSpacing.current

    Text(
        text = stringResource(item.labelRes),
        color = if (isSelected) colors.selectedTextColor else colors.unselectedTextColor,
        style = style,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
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

    val tint =
        animateColorAsState(
            targetValue = if (isSelected) colors.selectedIconColor else colors.unselectedIconColor,
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "bottom bar icon tint",
        )

    Box(
        modifier =
            Modifier
                .size(width = BottomBarIndicatorWidth, height = BottomBarIndicatorHeight)
                .clip(MaterialTheme.shapes.extraLarge)
                .indication(interactionSource = interactionSource, indication = ripple()),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .graphicsLayer(growIndicator)
                    .background(color = colors.selectedIndicatorColor, shape = MaterialTheme.shapes.extraLarge),
        )

        BottomBarAnimatedIcon(
            icons = item.icons,
            isSelected = isSelected,
            tint = { tint.value },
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
                toFilled = R.drawable.anim_novels_outline_to_filled,
                toOutline = R.drawable.anim_novels_filled_to_outline,
            ),
    ),
    RECENTS(
        destination = MainDestination.RECENTS,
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
    EXTENSIONS(
        destination = MainDestination.EXTENSIONS,
        labelRes = R.string.extensions,
        icons =
            BottomBarIconSet(
                outline = R.drawable.ic_extensions_outline_24dp,
                filled = R.drawable.ic_extensions_filled_24dp,
                toFilled = R.drawable.anim_extensions_outline_to_filled,
                toOutline = R.drawable.anim_extensions_filled_to_outline,
            ),
    ),
}
