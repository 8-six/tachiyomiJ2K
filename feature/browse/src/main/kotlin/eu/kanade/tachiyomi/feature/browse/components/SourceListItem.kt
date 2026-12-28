package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.components.TachiCompactRow
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIcon
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIconSize
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.BrowseSourceRow
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.core.ui.R as UiR

internal const val NOTE_SEPARATOR = " • "

private val ChevronEdge = 12.dp

/** A source without covers: its name over its language. A long press opens the menu with what else it can do. */
@Composable
internal fun SourceListItem(
    row: BrowseSourceRow,
    iconUrl: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = row.source

    TachiCompactRow(
        title = sourceName(source),
        summary =
            listOfNotNull(
                sourceLanguage(source),
                stringResource(R.string.browse_note_last_used).takeIf { row.isLastUsed },
                stringResource(R.string.browse_note_novels).takeIf { source.kind == MediaKind.NOVEL },
            ).joinToString(separator = NOTE_SEPARATOR),
        icon = { SourceRowIcon(source = source, url = iconUrl) },
        modifier =
            modifier.combinedClickable(
                onLongClickLabel = stringResource(UiR.string.ui_more_options),
                onLongClick = onLongClick,
                onClick = onClick,
            ),
    ) {
        RowChevron()
    }
}

@Composable
@ReadOnlyComposable
internal fun sourceName(source: BrowseSource): String =
    if (source.isLocal) stringResource(R.string.browse_local_source) else source.name

@Composable
@ReadOnlyComposable
internal fun sourceLanguage(source: BrowseSource): String =
    if (source.isLocal) stringResource(R.string.browse_this_device) else languageTitle(source.language)

/** The icon at the start of a source's row. Local shows J2K's local library icon instead of one of its own. */
@Composable
internal fun SourceRowIcon(
    source: BrowseSource,
    url: String?,
) {
    TachiSourceIcon(
        name = source.name,
        url = url.takeUnless { source.isLocal },
        size = TachiSourceIconSize,
        fallback = if (source.isLocal) painterResource(R.drawable.ic_local_library_24dp) else null,
    )
}

/** Says that a row leads somewhere; the row itself is what is pressed. */
@Composable
internal fun RowChevron() {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = scaled(ChevronEdge)),
    )
}

@Preview(widthDp = 360)
@Composable
private fun SourceListItemPreview() {
    TachiTheme(dynamicColor = false) {
        SourceListItem(
            row =
                BrowseSourceRow(
                    source = BrowseSource(id = 1L, name = "MangaDex", language = "en"),
                    isLastUsed = true,
                ),
            iconUrl = null,
            onClick = {},
            onLongClick = {},
        )
    }
}
