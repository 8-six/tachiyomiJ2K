package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.components.LibraryFormat

/** What this page offers for [row]. */
@Composable
internal fun CategoryMenuPage.choice(
    row: CategoryRow,
    settings: CategorySettings,
    actions: CategoryMenuActions,
): CategoryChoice {
    val details = row.details
    val flags = settings.flags

    return when (this) {
        CategoryMenuPage.FORMAT -> {
            CategoryChoice(
                options = LibraryFormat.entries.map { format -> stringResource(format.label) },
                selected = settings.format.ordinal,
                onSelect = { index -> actions.onFormatPick(LibraryFormat.entries[index]) },
                icons = LibraryFormat.entries.map { format -> format.icon },
            )
        }

        CategoryMenuPage.SCHEDULE -> {
            CategoryChoice(
                options = UpdateIntervals.map { (_, label) -> stringResource(label) },
                selected = UpdateIntervals.indexOfFirst { (hours, _) -> hours == details.updateInterval },
                onSelect = { index ->
                    actions.onDetailsChange(details.copy(updateInterval = UpdateIntervals[index].first))
                },
            )
        }

        CategoryMenuPage.DOWNLOADS -> {
            CategoryChoice(
                options = CategoryFlag.entries.map { flag -> stringResource(flag.label) },
                selected = CategoryFlag.entries.indexOf(flags.download),
                onSelect = { index -> actions.onFlagsChange(CategoryFlags(download = CategoryFlag.entries[index])) },
            )
        }

        CategoryMenuPage.GLOBAL_UPDATE -> {
            CategoryChoice(
                options = CategoryFlag.entries.map { flag -> stringResource(flag.label) },
                selected = CategoryFlag.entries.indexOf(flags.update),
                onSelect = { index -> actions.onFlagsChange(CategoryFlags(update = CategoryFlag.entries[index])) },
            )
        }

        CategoryMenuPage.STATUS -> {
            CategoryChoice(
                options = TrackerStatuses.map { (_, label) -> stringResource(label) },
                selected = TrackerStatuses.indexOfFirst { (status, _) -> status == details.trackerStatus },
                onSelect = { index ->
                    actions.onDetailsChange(details.copy(trackerStatus = TrackerStatuses[index].first))
                },
            )
        }

        CategoryMenuPage.PARENT -> {
            CategoryChoice(
                options = listOf(stringResource(R.string.library_category_parent_none)) + settings.parents,
                selected = settings.parents.indexOf(details.parentName) + 1,
                onSelect = { index ->
                    actions.onDetailsChange(details.copy(parentName = settings.parents.getOrNull(index - 1)))
                },
            )
        }
    }
}
