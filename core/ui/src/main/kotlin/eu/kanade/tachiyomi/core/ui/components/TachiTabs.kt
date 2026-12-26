package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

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

/**
 * Tabs named by [titles], each as wide as its name asks. They share what room is left between them, and scroll once
 * the names do not fit, so a large font cuts none.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiTitleTabs(
    @Suppress("UnstableCollections") titles: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tabModifier: (Int) -> Modifier = { Modifier },
) {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.titleSmall
    val density = LocalDensity.current
    val widths =
        remember(titles, style, density) {
            titles.map { title ->
                val text = measurer.measure(text = title, style = style).size

                with(density) { text.width.toDp() } + TabLabelPadding * 2
            }
        }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val spare = (maxWidth - widths.fold(0.dp) { sum, width -> sum + width }).coerceAtLeast(0.dp) / titles.size

        PrimaryScrollableTabRow(
            selectedTabIndex = selected,
            containerColor = Color.Transparent,
            edgePadding = 0.dp,
            minTabWidth = 0.dp,
        ) {
            titles.forEachIndexed { index, title ->
                TachiTab(
                    selected = index == selected,
                    onClick = { onSelect(index) },
                    text = { Text(text = title, maxLines = 1, softWrap = false) },
                    modifier =
                        tabModifier(index)
                            .width(widths[index] + spare)
                            .heightIn(min = TachiTokens.TouchTarget),
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// The space Material leaves on each side of a tab's text.
private val TabLabelPadding = 16.dp
