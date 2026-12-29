package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.tachiCountRoll

/** How many are picked, as [label] says it. The number rolls up or down as picks come and go. */
@Composable
fun TachiSelectionCount(
    count: Int,
    label: @Composable (count: Int) -> String,
    modifier: Modifier = Modifier,
) {
    val isReduced = LocalReduceMotion.current

    AnimatedContent(
        targetState = count,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        transitionSpec = { tachiCountRoll(isUp = targetState > initialState, isReduced = isReduced) },
        label = "selected count",
    ) { picked ->
        Text(text = label(picked), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
