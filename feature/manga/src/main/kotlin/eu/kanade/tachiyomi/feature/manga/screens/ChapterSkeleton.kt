package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.LOADING_DELAY_MILLIS
import kotlinx.coroutines.delay
import eu.kanade.tachiyomi.core.ui.R as CoreUiR

private const val ROWS = 6
private const val TITLE_WIDTH = 0.45f
private const val DATE_WIDTH = 0.25f
private const val DIM = 0.6f
private const val PULSE_MILLIS = 800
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
    val alpha = pulse()

    Column(modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label }) {
        repeat(ROWS) { SkeletonRow(modifier = Modifier.graphicsLayer { this.alpha = alpha.value }) }
    }
}

@Composable
private fun pulse(): State<Float> {
    if (LocalReduceMotion.current) return remember { mutableFloatStateOf(1f) }

    return rememberInfiniteTransition(label = "chapter skeleton").animateFloat(
        initialValue = DIM,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(PULSE_MILLIS), repeatMode = RepeatMode.Reverse),
        label = "pulse",
    )
}

@Composable
private fun SkeletonRow(modifier: Modifier = Modifier) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.rowHeight)
                .padding(
                    horizontal = LocalTachiSpacing.current.scaled(16.dp),
                    vertical = LocalTachiSpacing.current.scaled(8.dp),
                ),
        verticalArrangement = Arrangement.spacedBy(space = 6.dp, alignment = Alignment.CenterVertically),
    ) {
        SkeletonBar(width = TITLE_WIDTH, modifier = Modifier.height(TitleHeight))
        SkeletonBar(width = DATE_WIDTH, modifier = Modifier.height(DateHeight))
    }
}

@Composable
private fun SkeletonBar(
    width: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth(width)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    )
}
