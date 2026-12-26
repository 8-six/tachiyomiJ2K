package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private val RowEdge = 16.dp

/** What a row leaves after a last icon button, so that the icon ends where a switch does in the rows beside it. */
val TachiSpacing.trailingIconEdge: Dp
    get() = scaled(RowEdge) - (control - TachiTokens.Icon) / 2
