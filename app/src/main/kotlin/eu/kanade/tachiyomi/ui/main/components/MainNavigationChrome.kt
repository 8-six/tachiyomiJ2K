package eu.kanade.tachiyomi.ui.main.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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

private val BottomBarMinHeight = 80.dp
private val FloatingMinHeight = 64.dp
private val FloatingMargin = 16.dp
private val FloatingShadow = 4.dp
private val BottomBarIndicatorWidth = 64.dp
private val BottomBarIndicatorHeight = 32.dp
private val BottomBarIconSize = 24.dp
private val BottomBarLabelMinFontSize = 8.sp
private val BottomBarLabelMaxFontSize = 12.sp

fun bottomNavItemTag(destination: MainDestination): String = "bottom_nav_${destination.name.lowercase()}"

@Composable
internal fun MainBottomBar(
    destination: MainDestination,
    isNovelTabVisible: Boolean,
    style: BottomBarStyle,
    onDestinationSelect: (MainDestination) -> Unit,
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
                    navLabels = style.navLabels,
                    onDestinationSelect = onDestinationSelect,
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
    navLabels: Int,
    onDestinationSelect: (MainDestination) -> Unit,
) {
    val spacing = LocalTachiSpacing.current
    val colors = NavigationBarItemDefaults.colors()
    val tabName = stringResource(item.labelRes)
    val itemModifier =
        Modifier
            .weight(1f)
            .selectable(
                selected = isSelected,
                onClick = { onDestinationSelect(item.destination) },
                role = Role.Tab,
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
        BottomBarIcon(
            item = item,
            isSelected = isSelected,
            colors = colors,
        )

        if (showsNavLabel(navLabels = navLabels, isSelected = isSelected)) {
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
        maxLines = 2,
        softWrap = true,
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
) {
    Box(
        modifier =
            Modifier
                .size(width = BottomBarIndicatorWidth, height = BottomBarIndicatorHeight)
                .clip(CircleShape)
                .background(if (isSelected) colors.selectedIndicatorColor else Color.Transparent),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(if (isSelected) item.selectedIconRes else item.iconRes),
            contentDescription = null,
            tint = if (isSelected) colors.selectedIconColor else colors.unselectedIconColor,
            modifier = Modifier.size(BottomBarIconSize),
        )
    }
}

private enum class BottomDestination(
    val destination: MainDestination,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    @DrawableRes val selectedIconRes: Int,
) {
    LIBRARY(
        destination = MainDestination.LIBRARY,
        labelRes = R.string.library,
        iconRes = R.drawable.ic_library_outline_24dp,
        selectedIconRes = R.drawable.ic_library_filled_24dp,
    ),
    NOVELS(
        destination = MainDestination.NOVELS,
        labelRes = R.string.novels,
        iconRes = DesignSystemR.drawable.ic_novels_outline_24dp,
        selectedIconRes = DesignSystemR.drawable.ic_novels_filled_24dp,
    ),
    RECENTS(
        destination = MainDestination.RECENTS_GROUPED,
        labelRes = R.string.recents,
        iconRes = R.drawable.ic_recents_outline_24dp,
        selectedIconRes = R.drawable.ic_recents_filled_24dp,
    ),
    BROWSE(
        destination = MainDestination.BROWSE,
        labelRes = R.string.browse,
        iconRes = R.drawable.ic_browse_outline_24dp,
        selectedIconRes = R.drawable.ic_browse_filled_24dp,
    ),
}
