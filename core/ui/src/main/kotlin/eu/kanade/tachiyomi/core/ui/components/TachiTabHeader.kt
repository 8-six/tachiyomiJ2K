package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The header of the main tabs, as J2K's expanded app bar: the big title that scrolls away and the floating search
 * [card] under it. The card gets the modifier that places it, so every tab keeps the same distances. [actions] stand
 * at the end of the title and leave with it.
 */
@Suppress("LongParameterList") // The title, how it scrolls and the slots around it.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiTabHeader(
    title: String,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
    toolbarRowHeight: Dp = 0.dp,
    actions: @Composable RowScope.() -> Unit = {},
    card: @Composable (Modifier) -> Unit,
) {
    Column(modifier = modifier.windowInsetsPadding(TopAppBarDefaults.windowInsets)) {
        TachiCollapsingTitle(
            title = title,
            scrollBehavior = scrollBehavior,
            toolbarRowHeight = toolbarRowHeight,
            actions = actions,
        )
        card(Modifier.tachiSearchCardPlace())
    }
}
