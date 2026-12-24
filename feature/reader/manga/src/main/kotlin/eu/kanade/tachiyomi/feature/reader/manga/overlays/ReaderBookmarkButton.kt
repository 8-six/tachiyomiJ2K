package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.annotation.StringRes
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.domain.library.LibraryBookmarkColors
import eu.kanade.tachiyomi.feature.reader.manga.R

// J2K's bookmark colours, by the names the library search uses.
private val Colors =
    listOf(
        "default" to R.string.manga_reader_bookmark_default,
        "red" to R.string.manga_reader_bookmark_red,
        "orange" to R.string.manga_reader_bookmark_orange,
        "yellow" to R.string.manga_reader_bookmark_yellow,
        "green" to R.string.manga_reader_bookmark_green,
        "blue" to R.string.manga_reader_bookmark_blue,
        "purple" to R.string.manga_reader_bookmark_purple,
        "pink" to R.string.manga_reader_bookmark_pink,
    )

/** J2K's chapter list bookmark button: a tap toggles the bookmark, a long press picks its colour. */
@Composable
internal fun ReaderBookmarkButton(
    isBookmarked: Boolean,
    color: Int,
    onToggle: () -> Unit,
    onPickColor: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isPicking by remember { mutableStateOf(false) }

    Box(
        modifier =
            modifier
                .sizeIn(minWidth = TachiTokens.TouchTarget, minHeight = TachiTokens.TouchTarget)
                .combinedClickable(
                    role = Role.Button,
                    onLongClickLabel = stringResource(R.string.manga_reader_bookmark_color),
                    onLongClick = { isPicking = true },
                    onClick = onToggle,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter =
                painterResource(
                    if (isBookmarked) R.drawable.ic_bookmark_24dp else R.drawable.ic_bookmark_border_24dp,
                ),
            contentDescription =
                stringResource(
                    if (isBookmarked) R.string.manga_reader_remove_bookmark else R.string.manga_reader_bookmark,
                ),
            tint = bookmarkTint(isBookmarked = isBookmarked, color = color),
        )
        TachiDropdownMenu(expanded = isPicking, onDismissRequest = { isPicking = false }) {
            Colors.forEach { (name, label) ->
                BookmarkColorItem(
                    label = label,
                    color = LibraryBookmarkColors.colorForName(name) ?: 0,
                    onClick = { picked ->
                        isPicking = false
                        onPickColor(picked)
                    },
                )
            }
        }
    }
}

@Composable
private fun BookmarkColorItem(
    @StringRes label: Int,
    color: Int,
    onClick: (Int) -> Unit,
) {
    TachiMenuItem(
        text = { Text(text = stringResource(label)) },
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_bookmark_24dp),
                contentDescription = null,
                tint = bookmarkTint(isBookmarked = true, color = color),
            )
        },
        onClick = { onClick(color) },
    )
}

@Composable
@ReadOnlyComposable
private fun bookmarkTint(
    isBookmarked: Boolean,
    color: Int,
): Color =
    when {
        !isBookmarked -> MaterialTheme.colorScheme.onSurfaceVariant
        color == 0 -> MaterialTheme.colorScheme.primary
        else -> Color(color)
    }
