package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import eu.kanade.tachiyomi.core.preferences.FlashColor
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderFlash
import kotlinx.coroutines.delay

const val MANGA_READER_FLASH_TAG = "manga_reader_flash"

/** J2K's e-ink flash: the screen turns black or white for the flash duration, white then black when asked. */
@Composable
internal fun ReaderFlashOverlay(
    flash: ReaderFlash?,
    modifier: Modifier = Modifier,
) {
    var color by remember { mutableStateOf<Color?>(null) }
    // A flash from before the reader came back, after a rotation for example, is not shown again.
    val initialId = remember { flash?.id }

    LaunchedEffect(flash?.id) {
        val shown = flash?.takeIf { flashed -> flashed.id != initialId }

        if (shown != null) {
            val half = shown.durationMillis / 2L

            color = if (shown.color == FlashColor.BLACK) Color.Black else Color.White
            delay(half)

            if (shown.color == FlashColor.WHITE_BLACK) color = Color.Black
            delay(half)
            color = null
        }
    }

    color?.let { shown -> Box(modifier = modifier.fillMaxSize().background(shown).testTag(MANGA_READER_FLASH_TAG)) }
}
