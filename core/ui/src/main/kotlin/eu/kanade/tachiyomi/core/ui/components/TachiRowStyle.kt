package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

/** Where a choice row sits: the room at its sides, between its control and label, above and below, and its height. */
@Immutable
data class TachiRowStyle(
    val edge: Dp = 0.dp,
    val gap: Dp = 8.dp,
    val minHeight: Dp = TachiTokens.TouchTarget,
    val vertical: Dp = 0.dp,
)
