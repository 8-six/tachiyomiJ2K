package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconToggleButton
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIcon
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.trailingIconEdge
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.BrowseSourceRow
import eu.kanade.tachiyomi.feature.browse.R
import java.util.Locale

private val SourceIconSize = 32.dp

// What the row leaves over and under its icon, so the room is the same on every side.
private val IconRoom = 8.dp
private val RowSpacing = 16.dp

/**
 * One J2K source row: the icon, the name with its language when the row sits outside its language section,
 * "Latest" when the source has it, and the pin. A long press opens the row's menu.
 */
@Suppress("LongParameterList") // The row, its icon and the four actions a row offers.
@Composable
internal fun SourceListItem(
    row: BrowseSourceRow,
    iconUrl: String?,
    onClick: () -> Unit,
    onLatestClick: () -> Unit,
    onPinClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val name = sourceName(row)
    val spacing = LocalTachiSpacing.current

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = spacing.rowHeight)
                .combinedClickable(onLongClick = onLongClick, onClick = onClick)
                .padding(start = spacing.scaled(IconRoom), end = spacing.trailingIconEdge),
        horizontalArrangement = Arrangement.spacedBy(scaled(RowSpacing)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(name = name, url = iconUrl, isLocal = row.source.isLocal)

        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        if (row.source.isLatestSupported) {
            // On every row, so it stands back behind the names.
            TachiTextButton(
                onClick = onLatestClick,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                modifier = Modifier.heightIn(min = TachiTokens.TouchTarget),
            ) {
                Text(text = stringResource(R.string.browse_latest))
            }
        }

        val pinLabel = stringResource(if (row.isPinned) R.string.browse_unpin else R.string.browse_pin)

        TachiTooltip(label = pinLabel) {
            TachiIconToggleButton(
                checked = row.isPinned,
                onCheckedChange = { onPinClick() },
                modifier = Modifier.size(spacing.control),
            ) {
                Icon(
                    painter =
                        painterResource(
                            if (row.isPinned) R.drawable.ic_pin_24dp else R.drawable.ic_pin_outline_24dp,
                        ),
                    contentDescription = pinLabel,
                    tint =
                        if (row.isPinned) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    modifier = Modifier.size(TachiTokens.Icon),
                )
            }
        }
    }
}

/** J2K's `Source.toString()` where the language is shown: "name (LANG)". Local always reads as its own name. */
@Composable
@ReadOnlyComposable
internal fun sourceName(row: BrowseSourceRow): String {
    val name = if (row.source.isLocal) stringResource(R.string.browse_local_source) else row.source.name

    return if (row.isShowingLanguage) {
        stringResource(R.string.browse_source_with_language, name, row.source.language.uppercase(Locale.ROOT))
    } else {
        name
    }
}

@Preview(widthDp = 360)
@Composable
private fun SourceListItemPreview() {
    TachiTheme(dynamicColor = false) {
        SourceListItem(
            row =
                BrowseSourceRow(
                    source = BrowseSource(id = 1L, name = "MangaDex", language = "en", isLatestSupported = true),
                    isPinned = true,
                    isShowingLanguage = true,
                ),
            iconUrl = null,
            onClick = {},
            onLatestClick = {},
            onPinClick = {},
        )
    }
}

// Local shows J2K's local library icon instead of one of its own.
@Composable
private fun RowIcon(
    name: String,
    url: String?,
    isLocal: Boolean,
) {
    TachiSourceIcon(
        name = name,
        url = url.takeUnless { isLocal },
        size = SourceIconSize,
        fallback = if (isLocal) painterResource(R.drawable.ic_local_library_24dp) else null,
    )
}
