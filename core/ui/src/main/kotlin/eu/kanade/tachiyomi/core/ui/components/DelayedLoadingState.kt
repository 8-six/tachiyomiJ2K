package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay

/** A load shorter than this shows no indicator: one that only flashes reads as a glitch. */
const val LOADING_DELAY_MILLIS = 300L

/**
 * [LoadingState] that waits [LOADING_DELAY_MILLIS] before it shows, keeping its place meanwhile. Replace it with the
 * content without a fade from nothing, or the screen goes empty between the two.
 */
@Composable
fun DelayedLoadingState(
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    var isDue by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(LOADING_DELAY_MILLIS)
        isDue = true
    }

    if (isDue) LoadingState(modifier = modifier, label = label) else Box(modifier = modifier)
}
