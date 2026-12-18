package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.preferences.DEVICE_BATTERY_NOT_LOW
import eu.kanade.tachiyomi.core.preferences.DEVICE_CHARGING
import eu.kanade.tachiyomi.core.preferences.DEVICE_ONLY_ON_WIFI
import eu.kanade.tachiyomi.core.preferences.MANGA_HAS_UNREAD
import eu.kanade.tachiyomi.core.preferences.MANGA_NON_COMPLETED
import eu.kanade.tachiyomi.core.preferences.MANGA_NON_READ
import eu.kanade.tachiyomi.core.preferences.MARK_DUPLICATE_CHAPTER_READ_EXISTING
import eu.kanade.tachiyomi.core.preferences.MARK_DUPLICATE_CHAPTER_READ_NEW
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategoryUpdates
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategoryUpdatesRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsMultiChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsMultiChoiceRow
import eu.kanade.tachiyomi.feature.settings.state.DEFAULT_CATEGORY_ALWAYS_ASK
import eu.kanade.tachiyomi.feature.settings.state.DEFAULT_CATEGORY_LAST_USED
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryCategory
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryState

private val DEFAULTS = SettingsLibraryState()
private val DEVICE_RESTRICTIONS = listOf(DEVICE_ONLY_ON_WIFI, DEVICE_CHARGING, DEVICE_BATTERY_NOT_LOW)
private val ENTRY_RESTRICTIONS = listOf(MANGA_HAS_UNREAD, MANGA_NON_READ, MANGA_NON_COMPLETED)
private val DUPLICATE_READ = listOf(MARK_DUPLICATE_CHAPTER_READ_EXISTING, MARK_DUPLICATE_CHAPTER_READ_NEW)

// J2K's id of the default category, the one every entry without a category sits in.
private const val DEFAULT_CATEGORY_ID = 0L

@Composable
internal fun DefaultCategoryRow(
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val values =
        listOf(DEFAULT_CATEGORY_LAST_USED, DEFAULT_CATEGORY_ALWAYS_ASK, DEFAULT_CATEGORY_ID.toInt()) +
            library.categories.map { category -> category.id.toInt() }

    val labels =
        listOf(
            stringResource(R.string.last_used),
            stringResource(R.string.always_ask),
            stringResource(R.string.default_category_name),
        ) + library.categories.map { category -> categoryLabel(category) }

    SettingsChoiceRow(
        item = SettingsItems.defaultCategory,
        choice =
            SettingsChoice(
                options = labels,
                // A deleted category falls back to "last used", as J2K's summary does.
                selectedIndex = values.indexOf(library.defaultCategory).coerceAtLeast(0),
                defaultIndex = values.indexOf(DEFAULTS.defaultCategory),
            ),
        onSelect = { index -> onEvent(SettingsEvent.DefaultCategoryChanged(values[index])) },
        marks = marks,
    )
}

@Composable
internal fun MarkDuplicateReadRow(
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsMultiChoiceRow(
        item = SettingsItems.markDuplicateRead,
        choice =
            setChoice(
                values = DUPLICATE_READ,
                labels =
                    listOf(
                        stringResource(R.string.pref_mark_duplicate_read_chapter_read_existing),
                        stringResource(R.string.pref_mark_duplicate_read_chapter_read_new),
                    ),
                selection = library.markDuplicateRead to DEFAULTS.markDuplicateRead,
                noneLabel = stringResource(R.string.never),
            ),
        onConfirm = { indices -> onEvent(SettingsEvent.MarkDuplicateReadChanged(DUPLICATE_READ.valuesAt(indices))) },
        marks = marks,
    )
}

@Composable
internal fun DeviceRestrictionsRow(
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsMultiChoiceRow(
        item = SettingsItems.updateDeviceRestrictions,
        choice =
            setChoice(
                values = DEVICE_RESTRICTIONS,
                labels =
                    listOf(
                        stringResource(R.string.wifi),
                        stringResource(R.string.charging),
                        stringResource(R.string.battery_not_low),
                    ),
                selection = library.updateDeviceRestrictions to DEFAULTS.updateDeviceRestrictions,
                noneLabel = stringResource(R.string.none),
            ),
        onConfirm = { indices ->
            onEvent(SettingsEvent.UpdateDeviceRestrictionsChanged(DEVICE_RESTRICTIONS.valuesAt(indices)))
        },
        marks = marks,
    )
}

@Composable
internal fun EntryRestrictionsRow(
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsMultiChoiceRow(
        item = SettingsItems.updateEntryRestrictions,
        choice =
            setChoice(
                values = ENTRY_RESTRICTIONS,
                labels =
                    listOf(
                        stringResource(R.string.pref_update_only_completely_read),
                        stringResource(R.string.pref_update_only_started),
                        stringResource(R.string.pref_update_only_non_completed),
                    ),
                selection = library.updateEntryRestrictions to DEFAULTS.updateEntryRestrictions,
                noneLabel = stringResource(R.string.none),
            ),
        onConfirm = { indices ->
            onEvent(SettingsEvent.UpdateEntryRestrictionsChanged(ENTRY_RESTRICTIONS.valuesAt(indices)))
        },
        marks = marks,
    )
}

@Composable
internal fun UpdateCategoriesRow(
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategoryUpdatesRow(
        item = SettingsItems.updateCategories,
        updates =
            SettingsCategoryUpdates(
                categories = categoryOptions(library),
                included = library.updateCategories,
                excluded = library.updateCategoriesExcluded,
            ),
        onConfirm = { included, excluded -> onEvent(SettingsEvent.UpdateCategoriesChanged(included, excluded)) },
        marks = marks,
    )
}

private fun setChoice(
    values: List<String>,
    labels: List<String>,
    selection: Pair<Set<String>, Set<String>>,
    noneLabel: String,
): SettingsMultiChoice {
    val (selected, default) = selection

    return SettingsMultiChoice(
        options = labels,
        selectedIndices = values.indices.filterTo(mutableSetOf()) { index -> values[index] in selected },
        defaultIndices = values.indices.filterTo(mutableSetOf()) { index -> values[index] in default },
        noneLabel = noneLabel,
    )
}

/** The default category and the library's categories, each as its stored id and the label the lists show. */
@Composable
@ReadOnlyComposable
internal fun categoryOptions(library: SettingsLibraryState): List<Pair<String, String>> =
    listOf(DEFAULT_CATEGORY_ID.toString() to stringResource(R.string.default_category_name)) +
        library.categories.map { category -> category.id.toString() to categoryLabel(category) }

// Manga and novel categories share one list here, so a novel category says which library it belongs to.
@Composable
@ReadOnlyComposable
private fun categoryLabel(category: SettingsLibraryCategory): String =
    if (category.isNovel) stringResource(R.string.category_novel_, category.name) else category.name

private fun List<String>.valuesAt(indices: Set<Int>): Set<String> =
    indices.mapTo(mutableSetOf()) { index -> this[index] }
