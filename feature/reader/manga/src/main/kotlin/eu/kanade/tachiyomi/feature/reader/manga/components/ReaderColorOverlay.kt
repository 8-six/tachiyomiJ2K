package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.brightness
import eu.kanade.tachiyomi.feature.reader.manga.state.filterColor
import eu.kanade.tachiyomi.feature.reader.shared.readerDim

/**
 * J2K's colour filter and brightness overlays drawn over the viewer in its own draw pass: the filter blends with
 * what the pages drew, then the black dim for brightness below 0. No layer or bitmap copy is made.
 */
internal fun Modifier.readerColorOverlay(settings: MangaReaderSettings): Modifier {
    val filter = settings.filterColor()
    val dimmed = readerDim(settings.brightness)

    return if (filter == null) {
        dimmed
    } else {
        dimmed.drawWithContent {
            drawContent()
            drawRect(color = filter, blendMode = settings.colorFilterMode.blendMode)
        }
    }
}
