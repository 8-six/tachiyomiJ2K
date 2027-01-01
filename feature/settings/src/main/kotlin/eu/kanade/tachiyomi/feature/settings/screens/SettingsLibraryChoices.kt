@file:Suppress("TooManyFunctions") // One short function per list row of the page.

package eu.kanade.tachiyomi.feature.settings.screens

import android.content.res.Resources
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
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsMultiChoice
import eu.kanade.tachiyomi.feature.settings.state.DEFAULT_CATEGORY_ALWAYS_ASK
import eu.kanade.tachiyomi.feature.settings.state.DEFAULT_CATEGORY_LAST_USED
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryCategory
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryState

// The list rows of Settings > Library, for the page and for the settings search.

private val DEFAULTS = SettingsLibraryState()
internal val UPDATE_INTERVALS = listOf(0, 12, 24, 48, 72, 168)
internal val DEVICE_RESTRICTIONS = listOf(DEVICE_ONLY_ON_WIFI, DEVICE_CHARGING, DEVICE_BATTERY_NOT_LOW)
internal val ENTRY_RESTRICTIONS = listOf(MANGA_HAS_UNREAD, MANGA_NON_READ, MANGA_NON_COMPLETED)

internal val DUPLICATE_READ = listOf(MARK_DUPLICATE_CHAPTER_READ_EXISTING, MARK_DUPLICATE_CHAPTER_READ_NEW)

// J2K's id of the default category, the one every entry without a category sits in.
private const val DEFAULT_CATEGORY_ID = 0L

internal fun SettingsLibraryState.chapterNamesChoice(resources: Resources): SettingsChoice =
    indexChoice(
        labels =
            listOf(
                R.string.chapter_names_source,
                R.string.chapter_names_number_and_title,
                R.string.chapter_names_consistent,
            ).map(resources::getString),
        selected = chapterNameFormat,
        default = DEFAULTS.chapterNameFormat,
    )

internal fun SettingsLibraryState.autoRereadChoice(resources: Resources): SettingsChoice =
    indexChoice(
        labels =
            listOf(R.string.disabled, R.string.always_ask, R.string.reset_automatically).map(resources::getString),
        selected = autoReread,
        default = DEFAULTS.autoReread,
    )

internal fun SettingsLibraryState.updateIntervalChoice(resources: Resources): SettingsChoice =
    SettingsChoice(
        options =
            listOf(
                R.string.manual,
                R.string.every_12_hours,
                R.string.daily,
                R.string.every_2_days,
                R.string.every_3_days,
                R.string.weekly,
            ).map(resources::getString),
        selectedIndex = UPDATE_INTERVALS.indexOf(updateInterval).coerceAtLeast(0),
        defaultIndex = UPDATE_INTERVALS.indexOf(DEFAULTS.updateInterval),
    )

/** What `default_category` stores for each option of [defaultCategoryChoice]. */
internal val SettingsLibraryState.defaultCategoryValues: List<Int>
    get() =
        listOf(DEFAULT_CATEGORY_LAST_USED, DEFAULT_CATEGORY_ALWAYS_ASK, DEFAULT_CATEGORY_ID.toInt()) +
            categories.map { category -> category.id.toInt() }

internal fun SettingsLibraryState.defaultCategoryChoice(resources: Resources): SettingsChoice =
    SettingsChoice(
        options =
            listOf(R.string.last_used, R.string.always_ask, R.string.default_category_name).map(resources::getString) +
                categories.map { category -> category.label(resources) },
        // A deleted category falls back to "last used", as J2K's summary does.
        selectedIndex = defaultCategoryValues.indexOf(defaultCategory).coerceAtLeast(0),
        defaultIndex = defaultCategoryValues.indexOf(DEFAULTS.defaultCategory),
    )

internal fun SettingsLibraryState.markDuplicateReadChoice(resources: Resources): SettingsMultiChoice =
    setChoice(
        values = DUPLICATE_READ,
        labels =
            listOf(
                R.string.pref_mark_duplicate_read_chapter_read_existing,
                R.string.pref_mark_duplicate_read_chapter_read_new,
            ).map(resources::getString),
        selection = markDuplicateRead to DEFAULTS.markDuplicateRead,
        noneLabel = resources.getString(R.string.never),
    )

internal fun SettingsLibraryState.deviceRestrictionsChoice(resources: Resources): SettingsMultiChoice =
    setChoice(
        values = DEVICE_RESTRICTIONS,
        labels = listOf(R.string.wifi, R.string.charging, R.string.battery_not_low).map(resources::getString),
        selection = updateDeviceRestrictions to DEFAULTS.updateDeviceRestrictions,
        noneLabel = resources.getString(R.string.none),
    )

internal fun SettingsLibraryState.entryRestrictionsChoice(resources: Resources): SettingsMultiChoice =
    setChoice(
        values = ENTRY_RESTRICTIONS,
        labels =
            listOf(
                R.string.pref_update_only_completely_read,
                R.string.pref_update_only_started,
                R.string.pref_update_only_non_completed,
            ).map(resources::getString),
        selection = updateEntryRestrictions to DEFAULTS.updateEntryRestrictions,
        noneLabel = resources.getString(R.string.none),
    )

internal fun SettingsLibraryState.updateCategories(resources: Resources): SettingsCategoryUpdates =
    SettingsCategoryUpdates(
        categories = categoryOptions(resources),
        included = updateCategories,
        excluded = updateCategoriesExcluded,
    )

/** J2K names the row after what it can do: add the first category or edit the ones there are. */
internal fun SettingsLibraryState.editCategoriesTitle(resources: Resources): String =
    resources.getString(if (categories.isEmpty()) R.string.add_categories else R.string.edit_categories)

/** How many categories there are. Manga and novels have their own, so each is counted apart. */
internal fun SettingsLibraryState.categoryCount(resources: Resources): String? {
    val (novels, manga) = categories.partition { category -> category.isNovel }

    return listOfNotNull(
        manga.countLabel(resources),
        novels.countLabel(resources)?.let { count -> resources.getString(R.string.category_novel_, count) },
    ).joinToString().ifEmpty { null }
}

private fun List<SettingsLibraryCategory>.countLabel(resources: Resources): String? =
    size
        .takeIf { count -> count > 0 }
        ?.let { count -> resources.getQuantityString(R.plurals.category_plural, count, count) }

/** The default category and the library's categories, each as its stored id and the label the lists show. */
internal fun SettingsLibraryState.categoryOptions(resources: Resources): List<Pair<String, String>> =
    listOf(DEFAULT_CATEGORY_ID.toString() to resources.getString(R.string.default_category_name)) +
        categories.map { category -> category.id.toString() to category.label(resources) }

/** The values of [this] at the picked [indices]. */
internal fun List<String>.valuesAt(indices: Set<Int>): Set<String> =
    indices.mapTo(mutableSetOf()) { index -> this[index] }

// Manga and novel categories share one list here, so a novel category says which library it belongs to.
private fun SettingsLibraryCategory.label(resources: Resources): String =
    if (isNovel) resources.getString(R.string.category_novel_, name) else name

private fun indexChoice(
    labels: List<String>,
    selected: Int,
    default: Int,
) = SettingsChoice(
    options = labels,
    selectedIndex = selected.coerceIn(minimumValue = 0, maximumValue = labels.lastIndex),
    defaultIndex = default,
)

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
