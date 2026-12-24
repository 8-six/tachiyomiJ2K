package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent

/**
 * For what stands in for a cover, such as its title: not drawn once the picture is there. A page fades by each draw
 * call, so anything left under a cover shows through it on the way. Read in the draw, so nothing is composed again.
 */
fun Modifier.underCover(isCoverDrawn: () -> Boolean): Modifier =
    drawWithContent {
        if (!isCoverDrawn()) drawContent()
    }
