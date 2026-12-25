package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.compose.rememberLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner

/** Goes after the display, which picks the tabs in the same composition, and is drawn under its pages. */
@Composable
internal fun KeptTabPages(
    tabs: KeptTabs,
    motion: PageMotionState,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().zIndex(-1f)) {
        tabs.pages.forEach { tab ->
            key(tab.key) {
                tabs.states.SaveableStateProvider(tab.key) { KeptTabPage(tab = tab, motion = motion) }
            }
        }
    }
}

@Composable
private fun KeptTabPage(
    tab: KeptTab,
    motion: PageMotionState,
) {
    val dispatcher = rememberNavigationEventDispatcherOwner(enabled = tab.isShown)

    CompositionLocalProvider(
        LocalViewModelStoreOwner provides tab.viewModels,
        LocalLifecycleOwner provides rememberLifecycleOwner(maxLifecycle = tab.lifecycle),
        LocalNavigationEventDispatcherOwner provides dispatcher,
    ) {
        PageMotionLayer(
            motion = motion,
            transition = tab.coverPage.scope?.transition,
            page = tab.coverPage,
            modifier = Modifier.showsWhile { tab.isShown }.leavesFocus(isShown = tab.isShown),
        ) {
            EntryPage(entry = tab.entry, page = tab.coverPage)
        }
    }
}

// A covered page keeps its size, so nothing is measured when it comes back, but has no place: it is not drawn,
// touched or read out.
private fun Modifier.showsWhile(isShown: () -> Boolean): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)

        layout(width = placeable.width, height = placeable.height) {
            if (isShown()) placeable.place(x = 0, y = 0)
        }
    }

// A search field left behind would keep the keyboard open over the next page.
@Composable
private fun Modifier.leavesFocus(isShown: Boolean): Modifier {
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }

    SideEffect(isShown) {
        if (!isShown && isFocused) focusManager.clearFocus()
    }

    return onFocusChanged { state -> isFocused = state.hasFocus }
}

/** The display's own entry for a tab: an empty place, whose motion and lifecycle the page of [tabs] follows. */
@Composable
internal fun KeptTabPlace(
    tabs: KeptTabs,
    motion: PageMotionState,
    entry: NavEntry<NavKey>,
) {
    val scope = LocalNavAnimatedContentScope.current
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val viewModels = checkNotNull(LocalViewModelStoreOwner.current) { "The view model decorator goes first" }

    val tab =
        tabs.find(entry.contentKey)
            ?: KeptTab(entry = entry, scope = scope, motion = motion, viewModels = viewModels)
                .also { added -> tabs.pages += added }

    tab.show(entry = entry, scope = scope, lifecycle = lifecycle)

    DisposableEffect(tab, scope) {
        onDispose { tab.cover(scope) }
    }

    Box(modifier = Modifier.fillMaxSize())
}
