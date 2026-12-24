package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** The tabs over the pages of a sheet or a screen. */
@OptIn(ExperimentalMaterial3Api::class)
@NonRestartableComposable
@Composable
fun TachiTabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    containerColor: Color = TabRowDefaults.primaryContainerColor,
    tabs: @Composable () -> Unit,
) {
    PrimaryTabRow(
        selectedTabIndex = selectedTabIndex,
        modifier = modifier,
        containerColor = containerColor,
        tabs = tabs,
    )
}

/** One of a [TachiTabRow]'s tabs. */
@NonRestartableComposable
@Composable
fun TachiTab(
    selected: Boolean,
    onClick: () -> Unit,
    text: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    unselectedContentColor: Color = LocalContentColor.current,
) {
    Tab(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        text = text,
        unselectedContentColor = unselectedContentColor,
    )
}
