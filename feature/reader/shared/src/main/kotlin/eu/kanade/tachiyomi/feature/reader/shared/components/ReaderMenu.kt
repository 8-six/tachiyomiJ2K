package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.reader.shared.R
import eu.kanade.tachiyomi.core.ui.R as UiR

/** J2K's toolbar menu with the [actions] a reader has. Those that need a chapter wait until it [isReady]. */
@Suppress("UnstableCollections") // Lists are allowlisted as stable in config/compose-stability.conf.
@Composable
fun ReaderMenu(
    actions: List<ReaderMenuAction>,
    isBookmarked: Boolean,
    isReady: Boolean,
    onPick: (ReaderMenuAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        TachiIconButton(
            icon = Icons.Filled.MoreVert,
            contentDescription = stringResource(R.string.reader_more),
            onClick = { isOpen = true },
        )

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            actions.forEach { action ->
                TachiMenuItem(
                    text = { Text(text = stringResource(action.labelRes(isBookmarked = isBookmarked))) },
                    // A page the site refuses can still be opened there.
                    enabled = isReady || action == ReaderMenuAction.WEBVIEW,
                    onClick = {
                        isOpen = false
                        onPick(action)
                    },
                )
            }
        }
    }
}

@StringRes
private fun ReaderMenuAction.labelRes(isBookmarked: Boolean): Int =
    when (this) {
        ReaderMenuAction.BOOKMARK -> if (isBookmarked) R.string.reader_remove_bookmark else R.string.reader_bookmark
        ReaderMenuAction.HIGHLIGHTS -> R.string.reader_highlights
        ReaderMenuAction.CHAPTER_START -> R.string.reader_chapter_start
        ReaderMenuAction.RELOAD -> R.string.reader_reload_chapter
        ReaderMenuAction.WEBVIEW -> UiR.string.ui_open_in_webview
    }
