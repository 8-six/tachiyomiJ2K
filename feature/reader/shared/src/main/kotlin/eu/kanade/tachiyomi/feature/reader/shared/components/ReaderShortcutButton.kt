package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.reader.shared.R

/** One icon of the shortcut row, named by a tooltip on a long press. */
@Composable
fun ReaderShortcutButton(
    painter: Painter,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    TachiTooltip(label = label) {
        TachiIconButton(
            onClick = onClick,
            modifier = modifier.sizeIn(minWidth = TachiTokens.TouchTarget, minHeight = TachiTokens.TouchTarget),
            enabled = isEnabled,
        ) {
            Icon(painter = painter, contentDescription = label)
        }
    }
}

/** Opens the chapter list; the first shortcut of both readers. */
@NonRestartableComposable
@Composable
fun ReaderChaptersShortcut(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ReaderShortcutButton(
        painter = rememberVectorPainter(Icons.AutoMirrored.Filled.List),
        label = stringResource(R.string.reader_chapters),
        onClick = onClick,
        modifier = modifier,
    )
}

/** Opens the reader's settings sheet; the last shortcut of both readers. */
@NonRestartableComposable
@Composable
fun ReaderSettingsShortcut(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ReaderShortcutButton(
        painter = rememberVectorPainter(Icons.Filled.Settings),
        label = stringResource(R.string.reader_settings),
        onClick = onClick,
        modifier = modifier,
    )
}

/** J2K's auto-scroll action: starts hands-free reading, or stops it. */
@Composable
fun ReaderAutoScrollShortcut(
    isRunning: Boolean,
    isReady: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = if (isRunning) R.string.reader_auto_scroll_stop else R.string.reader_auto_scroll_start

    ReaderShortcutButton(
        painter =
            painterResource(
                if (isRunning) R.drawable.ic_reader_pause_24dp else R.drawable.ic_reader_play_arrow_24dp,
            ),
        label = stringResource(label),
        onClick = onClick,
        modifier = modifier,
        isEnabled = isRunning || isReady,
    )
}
