package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.tachiFadeThrough

/**
 * The inside of a [TachiDropdownMenu] whose entries open others in their place. The menu takes the size of the new
 * [page] while the old one fades, so neither is seen in a box of the wrong size.
 */
@Composable
fun <Page> TachiMenuPages(
    page: Page,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(Page) -> Unit,
) {
    val isReduced = LocalReduceMotion.current
    val resize = if (isReduced) snap() else MaterialTheme.motionScheme.fastSpatialSpec<IntSize>()

    AnimatedContent(
        targetState = page,
        modifier = modifier,
        transitionSpec = { tachiFadeThrough(isReduced) using SizeTransform { _, _ -> resize } },
        label = "menu page",
    ) { shown ->
        Column { content(shown) }
    }
}
