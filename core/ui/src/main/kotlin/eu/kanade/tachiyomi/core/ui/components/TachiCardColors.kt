package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.pow

// The share of the way to the background that each level goes.
private const val DEPTH_STEP = 0.39f

/** The color of a card, closer to the background for each [TachiCardDepth] around it. */
@Composable
@ReadOnlyComposable
fun tachiCardColor(): Color {
    val colors = MaterialTheme.colorScheme
    val depth = LocalCardDepth.current

    return if (depth == 0) {
        colors.surfaceContainerHigh
    } else {
        lerp(
            start = colors.background,
            stop = colors.surfaceContainerHigh,
            fraction = (1f - DEPTH_STEP).pow(depth),
        )
    }
}

@Composable
fun tachiItemColors(): ListItemColors = ListItemDefaults.colors(containerColor = tachiCardColor())

/** For rows that are not a list item. */
@Composable
@ReadOnlyComposable
fun Modifier.tachiCard(): Modifier = background(tachiCardColor())
