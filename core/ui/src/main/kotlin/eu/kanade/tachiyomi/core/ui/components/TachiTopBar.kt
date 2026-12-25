package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp

/**
 * The app's small top bar. [isTransparent] is for a bar over something that draws its own surface: a picture, the
 * reader's page or a pane. A page whose title folds uses [TachiLargeScaffold] instead.
 * It passes on the slots and placement of Material's bar that the screens use.
 */
@Suppress("LongParameterList")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    isTransparent: Boolean = false,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    expandedHeight: Dp = ToolbarHeight,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    TopAppBar(
        title = { ProvideTextStyle(value = toolbarTitleStyle(), content = title) },
        modifier = modifier,
        navigationIcon = { ToolbarNavigation(icon = navigationIcon) },
        actions = actions,
        expandedHeight = expandedHeight,
        windowInsets = windowInsets,
        colors =
            if (isTransparent) {
                TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    // Over a picture the actions need the contrast the way back has.
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface,
                )
            } else {
                TopAppBarDefaults.topAppBarColors()
            },
        scrollBehavior = scrollBehavior,
    )
}

/** [TachiTopBar] with a title of one line of text. */
@Suppress("LongParameterList")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiTopBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    TachiTopBar(
        title = { Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier,
        navigationIcon = navigationIcon,
        actions = actions,
        scrollBehavior = scrollBehavior,
    )
}
