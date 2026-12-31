package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

private val LabelMinSize = 9.sp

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

/** One of a [TachiTabRow]'s tabs. A [label] too long for its tab gets smaller rather than break. */
@NonRestartableComposable
@Composable
fun TachiTab(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    Tab(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        text = {
            Text(
                text = label,
                autoSize =
                    TextAutoSize.StepBased(
                        minFontSize = LabelMinSize,
                        maxFontSize = MaterialTheme.typography.titleSmall.fontSize,
                    ),
                maxLines = 1,
            )
        },
        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
