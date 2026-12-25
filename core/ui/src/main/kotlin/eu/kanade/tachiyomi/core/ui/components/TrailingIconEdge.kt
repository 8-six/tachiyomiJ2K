package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.ui.unit.Dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

/** What a row leaves after a last icon button, so that the icon ends where a switch does in the rows beside it. */
val TachiSpacing.trailingIconEdge: Dp
    get() = TachiTokens.ListHorizontalMargin - (control - TachiTokens.Icon) / 2
