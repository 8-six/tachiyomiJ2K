package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer

/**
 * For a small part of the page with a shadow. A page fades each thing it draws, and Android leaves shadows out of
 * that, so a dark block stayed where the part had gone. While its page fades, the part is drawn as one picture, its
 * shadow with it. [isFirstToGo] is for a button that floats over the page: it is gone before the page has moved far,
 * so it is not seen flying by itself.
 */
@Composable
fun Modifier.fadesWithPage(isFirstToGo: Boolean = false): Modifier {
    val page = LocalSharedCoverPage.current ?: return this

    return graphicsLayer {
        compositingStrategy = if (page.opacity() < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto

        if (isFirstToGo) alpha = (page.opacity() * 2f - 1f).coerceIn(minimumValue = 0f, maximumValue = 1f)
    }
}
