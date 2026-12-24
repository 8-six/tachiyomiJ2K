package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LoadingIndicatorDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The app's one "working on it" sign, wherever how far along is not known. Size it with [modifier]. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TachiLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    LoadingIndicator(modifier = modifier, color = color.takeOrElse { LoadingIndicatorDefaults.indicatorColor })
}

/** A thin ring around a small control, such as a download's: filled to [progress], or turning while it has none. */
@Suppress("LongParameterList") // The ring's size, colors and fill.
@Composable
fun TachiProgressRing(
    modifier: Modifier = Modifier,
    progress: (() -> Float)? = null,
    color: Color = Color.Unspecified,
    trackColor: Color = Color.Unspecified,
    strokeWidth: Dp = RingStroke,
) {
    val ring = color.takeOrElse { MaterialTheme.colorScheme.primary }

    if (progress == null) {
        CircularProgressIndicator(modifier = modifier, color = ring, strokeWidth = strokeWidth)
    } else {
        CircularProgressIndicator(
            progress = progress,
            modifier = modifier,
            color = ring,
            strokeWidth = strokeWidth,
            trackColor = trackColor.takeOrElse { ProgressIndicatorDefaults.circularDeterminateTrackColor },
        )
    }
}

/** The app's progress bar: filled to [progress], or running while how far along is not known. */
@Composable
fun TachiLinearProgress(
    modifier: Modifier = Modifier,
    progress: (() -> Float)? = null,
) {
    if (progress == null) {
        LinearProgressIndicator(modifier = modifier)
    } else {
        LinearProgressIndicator(progress = progress, modifier = modifier)
    }
}

private val RingStroke = 2.dp
