package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiSwipeRow
import eu.kanade.tachiyomi.feature.library.R

private val SwipeIconEdge = 24.dp

/**
 * J2K's gesture on a category header: swipe it to the right to update that category. The header springs back each time,
 * since the swipe only asks for the action. To the left the swipe is the page's.
 */
@Composable
internal fun LibrarySwipeHeader(
    onUpdate: (() -> Unit)?,
    onOtherSwipe: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val currentUpdate by rememberUpdatedState(onUpdate)
    val label = stringResource(R.string.library_swipe_refresh)

    TachiSwipeRow(
        onSwipe = {
            currentUpdate?.invoke()
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        },
        // The swipe has a spoken twin for screen readers.
        modifier = modifier.semantics { customActions = listOfNotNull(onUpdate?.let { spokenAction(label, it) }) },
        isEnabled = onUpdate != null,
        isEndToStartEnabled = false,
        isSpringingBack = true,
        onOtherSwipe = onOtherSwipe,
        background = { _, progress ->
            SwipeIcon(icon = rememberVectorPainter(Icons.Default.Refresh), progress = progress)
        },
        content = content,
    )
}

/** A work of the list format: swipe it to the right to download its next chapter. */
@Composable
internal fun LibrarySwipeEntry(
    onDownload: (() -> Unit)?,
    onOtherSwipe: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val currentDownload by rememberUpdatedState(onDownload)

    TachiSwipeRow(
        onSwipe = {
            currentDownload?.invoke()
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        },
        modifier = modifier,
        isEnabled = onDownload != null,
        isEndToStartEnabled = false,
        isSpringingBack = true,
        onOtherSwipe = onOtherSwipe,
        background = { _, progress ->
            SwipeIcon(icon = painterResource(R.drawable.ic_file_download_24dp), progress = progress)
        },
        content = content,
    )
}

private fun spokenAction(
    label: String,
    run: () -> Unit,
): CustomAccessibilityAction =
    CustomAccessibilityAction(label) {
        run()
        true
    }

@Composable
private fun SwipeIcon(
    icon: Painter,
    progress: () -> Float,
) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = scaled(SwipeIconEdge))
                .graphicsLayer { alpha = progress().coerceIn(minimumValue = 0f, maximumValue = 1f) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Icon(painter = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}
