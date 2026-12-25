package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize

private val ShortWindowHeight = 480.dp
private val WideWindowWidth = 600.dp

@Composable
@ReadOnlyComposable
internal fun readerWindowSize(): DpSize =
    with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize
            .toSize()
            .toDpSize()
    }

/** A phone on its side or in split screen, where every bar takes a large part of the page. */
internal val DpSize.isShort: Boolean
    get() = height < ShortWindowHeight

/** Wide enough for two rows of the bottom bar to stand side by side. */
internal val DpSize.isWide: Boolean
    get() = width >= WideWindowWidth
