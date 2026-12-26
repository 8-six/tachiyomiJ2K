package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.library.R

private val SeriesGap = 8.dp

/**
 * J2K's series type filter: one type at a time, picked again to clear it. Each type is the same 40 dp pill as the
 * other filters, so the groups line up.
 */
@Suppress("UnstableCollections") // The types come from the library state and change with it.
@Composable
internal fun DrawerSeriesTypes(
    seriesTypes: List<SeriesType>,
    filter: LibraryFilter,
    onFilterChange: (LibraryFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(scaled(SeriesGap))) {
        seriesTypes.forEach { type ->
            SeriesTypeChip(type = type, filter = filter, onFilterChange = onFilterChange)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SeriesTypeChip(
    type: SeriesType,
    filter: LibraryFilter,
    onFilterChange: (LibraryFilter) -> Unit,
) {
    val isPicked = filter.seriesType == type

    FilterToggle(
        label = stringResource(seriesTypeLabel(type)),
        isChecked = isPicked,
        onCheckedChange = { onFilterChange(filter.copy(seriesType = type.takeUnless { isPicked })) },
        shapes = loneFilterShapes(),
    )
}

internal fun seriesTypeLabel(type: SeriesType): Int =
    when (type) {
        SeriesType.MANGA -> R.string.library_series_manga
        SeriesType.MANHWA -> R.string.library_series_manhwa
        SeriesType.MANHUA -> R.string.library_series_manhua
        SeriesType.COMIC -> R.string.library_series_comic
        SeriesType.WEBTOON -> R.string.library_series_webtoon
    }
