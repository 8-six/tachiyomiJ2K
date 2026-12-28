package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private val Indent = 16.dp

/** How many folds the rows being composed are inside of. */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // The rows of a fold are anywhere inside it.
internal val LocalCardDepth = compositionLocalOf { 0 }

/**
 * Rows that a row above them opened: their cards are closer to the background than those of that row, and
 * [tachiIndent] starts their content further in. One inside another goes a level deeper. [isOpened] is false for a
 * row of the same list that no other opened.
 */
@Composable
fun TachiCardDepth(
    isOpened: Boolean = true,
    content: @Composable () -> Unit,
) {
    val depth = LocalCardDepth.current

    CompositionLocalProvider(value = LocalCardDepth provides if (isOpened) depth + 1 else depth, content = content)
}

/** A dialog or a sheet has cards of its own, however deep the row that opened it is. */
@Composable
internal fun TopCardDepth(content: @Composable () -> Unit) {
    CompositionLocalProvider(value = LocalCardDepth provides 0, content = content)
}

/** The room before the content of a row in a [TachiCardDepth]. It goes after the color and the press of the row. */
@Composable
@ReadOnlyComposable
fun Modifier.tachiIndent(): Modifier = padding(start = scaled(Indent) * LocalCardDepth.current)
