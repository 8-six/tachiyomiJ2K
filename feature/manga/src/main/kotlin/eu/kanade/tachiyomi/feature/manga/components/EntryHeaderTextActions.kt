package eu.kanade.tachiyomi.feature.manga.components

import android.content.ClipData
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.feature.manga.R
import kotlinx.coroutines.launch
import eu.kanade.tachiyomi.core.ui.R as UiR

/**
 * J2K's title and author: a tap offers a global search for the text or a copy, a long press copies it at once.
 * [content] draws the text with the modifier that takes the taps.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EntryTextActions(
    text: String,
    copiedLabel: Int,
    onGlobalSearch: (String) -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    val copy = rememberCopy(copiedLabel)
    val onLibrarySearch = LocalEntryLibrarySearch.current

    Box {
        content(
            Modifier.combinedClickable(
                onClickLabel = stringResource(R.string.entry_text_actions),
                onLongClickLabel = stringResource(UiR.string.ui_copy),
                onLongClick = { copy(text) },
                onClick = { isOpen = true },
            ),
        )

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            TachiMenuAction(
                label = stringResource(R.string.entry_text_global_search),
                icon = rememberVectorPainter(Icons.Filled.Search),
                onClick = {
                    isOpen = false
                    onGlobalSearch(text)
                },
            )
            onLibrarySearch?.let { search ->
                TachiMenuAction(
                    label = stringResource(R.string.entry_text_library_search),
                    icon = painterResource(R.drawable.ic_local_library_24dp),
                    onClick = {
                        isOpen = false
                        search(text)
                    },
                )
            }

            TachiMenuAction(
                label = stringResource(UiR.string.ui_copy),
                icon = painterResource(R.drawable.ic_content_copy_24dp),
                onClick = {
                    isOpen = false
                    copy(text)
                },
            )
        }
    }
}

// Android 13 and later show their own copy notice; older versions get J2K's toast.
@Composable
private fun rememberCopy(copiedLabel: Int): (String) -> Unit {
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val notice = stringResource(R.string.entry_text_copied, stringResource(copiedLabel))

    return remember(clipboard, context, scope, notice) {
        { text ->
            scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(text, text))) }

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                Toast.makeText(context, notice, Toast.LENGTH_SHORT).show()
            }
        }
    }
}

/** The header's "Search library" action, provided by the details screen; null hides the entry. */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Saves threading one menu action.
internal val LocalEntryLibrarySearch = staticCompositionLocalOf<((String) -> Unit)?> { null }
