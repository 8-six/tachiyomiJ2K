package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

/** J2K's action bar, the height of every toolbar of the app. */
internal val ToolbarHeight = 56.dp

private val ToolbarTitleSize = 20.sp

/** The title of a toolbar, whether it stands there or folds into it. */
@Composable
@ReadOnlyComposable
internal fun toolbarTitleStyle(): TextStyle = MaterialTheme.typography.titleLarge.copy(fontSize = ToolbarTitleSize)

/** Gives the way back the same room at every density, so its arrow and the title beside it never move. */
@Composable
internal fun ToolbarNavigation(icon: @Composable () -> Unit) {
    Layout(content = icon) { measurables, constraints ->
        val shown = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val iconWidth = shown.maxOfOrNull { it.width } ?: 0
        val height = shown.maxOfOrNull { it.height } ?: 0
        // A bar without a way back keeps no room for one.
        val width = if (iconWidth == 0) 0 else maxOf(a = iconWidth, b = TachiTokens.TouchTarget.roundToPx())

        layout(width = width, height = height) {
            shown.forEach { part -> part.placeRelative(x = (width - part.width) / 2, y = (height - part.height) / 2) }
        }
    }
}
