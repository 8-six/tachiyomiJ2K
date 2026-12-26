package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.domain.browse.SourceContentType
import eu.kanade.tachiyomi.feature.browse.R

private val ChipSpacing = 8.dp

/** J2K's All | Manga | Novel row, shown once both kinds of sources are listed. */
@Composable
internal fun BrowseContentTypeChips(
    selected: SourceContentType,
    onSelect: (SourceContentType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = TachiTokens.ListHorizontalMargin),
        horizontalArrangement = Arrangement.spacedBy(scaled(ChipSpacing)),
    ) {
        SourceContentType.entries.forEach { type ->
            TachiFilterChip(
                label = stringResource(type.labelRes()),
                selected = type == selected,
                onClick = { onSelect(type) },
            )
        }
    }
}

internal fun SourceContentType.labelRes(): Int =
    when (this) {
        SourceContentType.ALL -> R.string.browse_kind_all
        SourceContentType.MANGA -> R.string.browse_kind_manga
        SourceContentType.NOVEL -> R.string.browse_kind_novel
    }
