package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.LOADING_DELAY_MILLIS
import eu.kanade.tachiyomi.feature.manga.components.SkeletonBar
import eu.kanade.tachiyomi.feature.manga.components.skeletonPulse
import kotlinx.coroutines.delay
import eu.kanade.tachiyomi.core.ui.R as CoreUiR

private const val ROWS = 6
private const val TITLE_WIDTH = 0.45f
private const val DATE_WIDTH = 0.25f
private val TitleHeight = 14.dp
private val DateHeight = 10.dp

/**
 * Where the chapters of a first fetch will be: rows shaped like theirs, pulsing until they arrive. As the loading
 * indicators, it waits before it shows, and a reader who turned motion off gets still rows.
 */
@Composable
internal fun ChapterSkeleton(modifier: Modifier = Modifier) {
    var isDue by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(LOADING_DELAY_MILLIS)
        isDue = true
    }

    if (!isDue) return

    val label = stringResource(CoreUiR.string.ui_loading)
    val alpha = skeletonPulse()

    Column(modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label }) {
        repeat(ROWS) { SkeletonRow(modifier = Modifier.graphicsLayer { this.alpha = alpha.value }) }
    }
}

@Composable
private fun SkeletonRow(modifier: Modifier = Modifier) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.scaled(ChapterRowHeight))
                .padding(
                    horizontal = TachiTokens.CardTextMargin,
                    vertical = LocalTachiSpacing.current.scaled(ChapterTextGap),
                ),
        verticalArrangement = Arrangement.spacedBy(space = scaled(6.dp), alignment = Alignment.CenterVertically),
    ) {
        SkeletonBar(modifier = Modifier.fillMaxWidth(TITLE_WIDTH).height(TitleHeight))
        SkeletonBar(modifier = Modifier.fillMaxWidth(DATE_WIDTH).height(DateHeight))
    }
}
