package eu.kanade.tachiyomi.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.tachiBottomBarEnter
import eu.kanade.tachiyomi.core.designsystem.theme.tachiBottomBarExit
import eu.kanade.tachiyomi.core.designsystem.theme.tachiBottomBarSlideSpec
import eu.kanade.tachiyomi.core.designsystem.theme.tachiSideRailEnter
import eu.kanade.tachiyomi.core.designsystem.theme.tachiSideRailExit
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.ui.main.components.BottomBarStyle
import eu.kanade.tachiyomi.ui.main.components.BottomNavScrollConnection
import eu.kanade.tachiyomi.ui.main.components.MainBottomBar
import eu.kanade.tachiyomi.ui.main.components.MainSideRail
import eu.kanade.tachiyomi.ui.main.components.NavigationBarStripEffect
import eu.kanade.tachiyomi.ui.main.components.SideRailCollapsedWidth
import eu.kanade.tachiyomi.ui.main.components.SideRailExpandedWidth

private val RailExpandMinWidth = 1200.dp

@Suppress("LongParameterList") // State, destination, navigation callbacks and content are stable Compose parameters.
@Composable
fun MainContent(
    state: MainUiState,
    destination: MainDestination?,
    onEvent: (MainEvent) -> Unit,
    onDestinationSelect: (MainDestination) -> Unit,
    modifier: Modifier = Modifier,
    onTabLongPress: (MainDestination) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val latestContent = rememberUpdatedState(content)
    val movableContent = remember { movableContentOf { latestContent.value() } }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isSideNavigation =
            shouldUseSideNavigation(
                widthDp = maxWidth.value,
                mode = state.sideNavMode,
            )

        val isRailExpandable = maxWidth >= RailExpandMinWidth
        val onRecentsSelect = {
            onDestinationSelect(
                state.resolveRecents(destination = MainDestination.RECENTS_GROUPED, current = destination),
            )
        }

        if (isSideNavigation) {
            MainRailScaffold(
                state = state,
                destination = destination,
                onEvent = onEvent,
                onDestinationSelect = onDestinationSelect,
                onRecentsSelect = onRecentsSelect,
                onTabLongPress = onTabLongPress,
                isRailExpandable = isRailExpandable,
                content = movableContent,
            )
        } else {
            MainBottomScaffold(
                state = state,
                destination = destination,
                onEvent = onEvent,
                onDestinationSelect = { selected ->
                    onDestinationSelect(state.resolveRecents(destination = selected, current = destination))
                },
                onTabLongPress = onTabLongPress,
                content = movableContent,
            )
        }
    }
}

// The rail lies over the pages, which leave its room themselves (`navigationSpace`), so no page is resized.
@Suppress("LongParameterList") // The shell's state, events, rail callbacks and content.
@Composable
private fun MainRailScaffold(
    state: MainUiState,
    destination: MainDestination?,
    onEvent: (MainEvent) -> Unit,
    onDestinationSelect: (MainDestination) -> Unit,
    onRecentsSelect: () -> Unit,
    onTabLongPress: (MainDestination) -> Unit,
    isRailExpandable: Boolean,
    content: @Composable () -> Unit,
) {
    // The rail keeps the last tab lit while it slides out over a screen that has none.
    val lastDestination = remember { mutableStateOf(destination) }

    if (destination != null) lastDestination.value = destination

    val isReduced = LocalReduceMotion.current
    val isRightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
    // The rail and the pages' room grow and shrink together.
    val width by animateDpAsState(
        targetValue =
            if (state.isSideNavExpanded && isRailExpandable) SideRailExpandedWidth else SideRailCollapsedWidth,
        animationSpec = if (isReduced) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "side rail width",
    )
    val space = NavigationSpace(start = width)

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalNavigationSpace provides space) { content() }

        AnimatedVisibility(
            visible = destination != null,
            enter = tachiSideRailEnter(isReduced = isReduced, isRightToLeft = isRightToLeft),
            exit = tachiSideRailExit(isReduced = isReduced, isRightToLeft = isRightToLeft),
        ) {
            lastDestination.value?.let { shownDestination ->
                MainSideRail(
                    destination = shownDestination,
                    state = state,
                    onEvent = onEvent,
                    onDestinationSelect = onDestinationSelect,
                    onRecentsSelect = onRecentsSelect,
                    onLongPress = onTabLongPress,
                    canExpand = isRailExpandable,
                    width = width,
                )
            }
        }
    }
}

@Suppress("LongParameterList") // The shell's state, events and content.
@Composable
private fun MainBottomScaffold(
    state: MainUiState,
    destination: MainDestination?,
    onEvent: (MainEvent) -> Unit,
    onDestinationSelect: (MainDestination) -> Unit,
    onTabLongPress: (MainDestination) -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val thresholdPx = with(density) { TachiTokens.TouchTarget.toPx() }
    val latestOnEvent = rememberUpdatedState(onEvent)
    val scrollConnection =
        remember(thresholdPx) {
            BottomNavScrollConnection(
                thresholdPx = thresholdPx,
                onHide = { latestOnEvent.value(MainEvent.BottomNavVisibilityChanged(isVisible = false)) },
                onShow = { latestOnEvent.value(MainEvent.BottomNavVisibilityChanged(isVisible = true)) },
            )
        }

    val bottomBarDestination =
        destination?.takeIf { it.isBottomBarDestination() }

    // The bar keeps the last tab lit while it slides out over a screen that has none.
    val lastDestination = remember { mutableStateOf(bottomBarDestination) }

    if (bottomBarDestination != null) lastDestination.value = bottomBarDestination

    val isReduced = LocalReduceMotion.current
    val isBarShown = bottomBarDestination != null && state.isBottomNavVisible

    // The bar's height, kept while it is hidden or gone, and across a restore for a page composed before the bar.
    var barHeight by rememberSaveable { mutableFloatStateOf(0f) }

    val readBarHidden = rememberBarHidden(isShown = state.isBottomNavVisible, isReduced = isReduced)

    TachiScaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(left = 0, top = 0, right = 0, bottom = 0),
        bottomBar = {
            AnimatedVisibility(
                visible = isBarShown,
                enter = tachiBottomBarEnter(isReduced),
                exit = tachiBottomBarExit(isReduced),
            ) {
                if (!state.theme.isFloatingNavBar) NavigationBarStripEffect()

                lastDestination.value?.let { shownDestination ->
                    MainBottomBar(
                        destination = shownDestination,
                        isNovelTabVisible = state.isNovelTabVisible,
                        style = state.bottomBarStyle(),
                        onDestinationSelect = onDestinationSelect,
                        onLongPress = onTabLongPress,
                    )
                }
            }
        },
    ) { padding ->
        val measured = padding.calculateBottomPadding().value

        if (measured > 0f) barHeight = measured

        val barScroll = if (bottomBarDestination != null) Modifier.nestedScroll(scrollConnection) else Modifier

        // Every page keeps the whole height (`NavigationPage`), so the bar only slides over them.
        Box(modifier = Modifier.fillMaxSize().then(barScroll)) {
            val space = NavigationSpace(bottom = barHeight.dp, bottomHidden = readBarHidden)

            CompositionLocalProvider(LocalNavigationSpace provides space) { content() }
        }
    }
}

// How far the bar has slid away, following its own slide, for what rests on it.
@Composable
private fun rememberBarHidden(
    isShown: Boolean,
    isReduced: Boolean,
): () -> Float {
    val hidden =
        animateFloatAsState(
            targetValue = if (isShown) 0f else 1f,
            animationSpec = tachiBottomBarSlideSpec(isShown = isShown, isReduced = isReduced),
            label = "bottom bar hidden",
        )

    return remember(hidden) { { hidden.value } }
}

private fun MainUiState.bottomBarStyle(): BottomBarStyle =
    BottomBarStyle(navLabels = navLabels, isFloating = theme.isFloatingNavBar, badges = badges)

private fun MainDestination.isBottomBarDestination(): Boolean =
    when (this) {
        MainDestination.LIBRARY,
        MainDestination.NOVELS,
        MainDestination.RECENTS_GROUPED,
        MainDestination.RECENTS_ALL,
        MainDestination.HISTORY,
        MainDestination.UPDATES,
        MainDestination.UPCOMING,
        MainDestination.BROWSE,
        MainDestination.EXTENSIONS,
        -> true

        MainDestination.SETTINGS -> false
    }

@Preview
@Composable
private fun MainContentPreview() {
    TachiTheme(dynamicColor = false) {
        MainContent(
            state = MainUiState(isNovelAvailable = true),
            destination = MainDestination.LIBRARY,
            onEvent = {},
            onDestinationSelect = {},
        ) {
            Box(modifier = Modifier.fillMaxSize())
        }
    }
}
