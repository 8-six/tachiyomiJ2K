package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsActionRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsScaffold
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.components.rememberSettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.titleRes
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryCategory
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryState
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState

private val DEFAULTS = SettingsLibraryState()
private val UPDATE_INTERVALS = listOf(0, 12, 24, 48, 72, 168)

/** What the library holds, how it updates, and what a work's own page shows. */
@Composable
fun SettingsLibraryContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
) {
    val marks = rememberSettingsMarks(state = state, onEvent = onEvent, highlightKey = highlightKey)
    val library = state.library

    // Categories change in Edit categories, so the page reads them again each time it comes back.
    LifecycleResumeEffect(onEvent) {
        onEvent(SettingsEvent.CategoriesRequested)

        onPauseOrDispose {}
    }

    SettingsScaffold(
        titleRes = R.string.library,
        onBack = onBack,
        modifier = modifier,
    ) { padding ->
        TachiCardGroups(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            CategoriesSection(library = library, onEvent = onEvent, marks = marks)
            OrganizationSection(library = library, onEvent = onEvent, marks = marks)
            ChaptersSection(library = library, onEvent = onEvent, marks = marks)
            UpdatesSection(library = library, onEvent = onEvent, marks = marks)
            DetailsPageSection(state = state, onEvent = onEvent, marks = marks)
            SuggestionsSection(state = state, onEvent = onEvent, marks = marks)
        }
    }
}

@Composable
private fun OrganizationSection(
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.organization)
    SettingsSwitchRow(
        item = SettingsItems.removeArticles,
        checked = library.isRemovingArticles,
        onCheckedChange = { onEvent(SettingsEvent.RemoveArticlesChanged(it)) },
        marks = marks,
    )
    SettingsSwitchRow(
        item = SettingsItems.searchSuggestions,
        checked = library.isSearchSuggestionsShown,
        onCheckedChange = { onEvent(SettingsEvent.SearchSuggestionsChanged(it)) },
        marks = marks,
    )
    SettingsActionRow(
        item = SettingsItems.findDuplicates,
        onClick = { onEvent(SettingsEvent.FindDuplicatesRequested) },
        marks = marks,
    )
}

@Composable
private fun ChaptersSection(
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.chapters)
    SettingsChoiceRow(
        item = SettingsItems.chapterNames,
        choice =
            indexChoice(
                labels =
                    listOf(
                        stringResource(R.string.chapter_names_source),
                        stringResource(R.string.chapter_names_number_and_title),
                        stringResource(R.string.chapter_names_consistent),
                    ),
                selected = library.chapterNameFormat,
                default = DEFAULTS.chapterNameFormat,
            ),
        onSelect = { onEvent(SettingsEvent.ChapterNameFormatChanged(it)) },
        marks = marks,
    )
    SettingsChoiceRow(
        item = SettingsItems.autoReread,
        choice =
            indexChoice(
                labels =
                    listOf(
                        stringResource(R.string.disabled),
                        stringResource(R.string.always_ask),
                        stringResource(R.string.reset_automatically),
                    ),
                selected = library.autoReread,
                default = DEFAULTS.autoReread,
            ),
        onSelect = { onEvent(SettingsEvent.AutoRereadChanged(it)) },
        marks = marks,
    )
    SettingsSwitchRow(
        item = SettingsItems.smartScanlatorMerge,
        checked = library.isSmartScanlatorMerge,
        onCheckedChange = { onEvent(SettingsEvent.SmartScanlatorMergeChanged(it)) },
        marks = marks,
    )
    MarkDuplicateReadRow(library = library, onEvent = onEvent, marks = marks)
}

@Composable
private fun CategoriesSection(
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val count = library.categories.size

    SettingsCategory(titleRes = R.string.categories)
    SettingsActionRow(
        item = SettingsItems.editCategories,
        onClick = { onEvent(SettingsEvent.EditCategories) },
        marks = marks,
        summary = if (count > 0) pluralStringResource(R.plurals.category_plural, count, count) else null,
        title = stringResource(if (count > 0) R.string.edit_categories else R.string.add_categories),
    )

    if (library.hasSubcategories) {
        SettingsSwitchRow(
            item = SettingsItems.includeSubcategories,
            checked = library.isSubcategoryIncluded,
            onCheckedChange = { onEvent(SettingsEvent.SubcategoryIncludedChanged(it)) },
            marks = marks,
        )
    }

    DefaultCategoryRow(library = library, onEvent = onEvent, marks = marks)
}

@Composable
private fun UpdatesSection(
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.global_updates)
    SettingsChoiceRow(
        item = SettingsItems.updateInterval,
        choice =
            SettingsChoice(
                options =
                    listOf(
                        R.string.manual,
                        R.string.every_12_hours,
                        R.string.daily,
                        R.string.every_2_days,
                        R.string.every_3_days,
                        R.string.weekly,
                    ).map { label -> stringResource(label) },
                selectedIndex = UPDATE_INTERVALS.indexOf(library.updateInterval).coerceAtLeast(0),
                defaultIndex = UPDATE_INTERVALS.indexOf(DEFAULTS.updateInterval),
            ),
        onSelect = { index -> onEvent(SettingsEvent.UpdateIntervalChanged(UPDATE_INTERVALS[index])) },
        marks = marks,
    )

    // J2K hides the device restrictions while updates are manual: they only gate the scheduled job.
    if (library.updateInterval > 0) {
        DeviceRestrictionsRow(library = library, onEvent = onEvent, marks = marks)
    }

    EntryRestrictionsRow(library = library, onEvent = onEvent, marks = marks)
    UpdateCategoriesRow(library = library, onEvent = onEvent, marks = marks)
    SettingsSwitchRow(
        item = SettingsItems.refreshCovers,
        checked = library.isRefreshingCovers,
        onCheckedChange = { onEvent(SettingsEvent.RefreshCoversChanged(it)) },
        marks = marks,
    )
    SettingsSwitchRow(
        item = SettingsItems.webhook,
        checked = library.isWebhookEnabled,
        onCheckedChange = { onEvent(SettingsEvent.WebhookChanged(it)) },
        marks = marks,
    )

    if (library.isWebhookEnabled) {
        WebhookUrlRow(library = library, onEvent = onEvent, marks = marks)
    }
}

@Composable
private fun DetailsPageSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.details_page)
    SettingsSwitchRow(
        item = SettingsItems.mangaDetailsTheme,
        checked = state.isMangaDetailsThemed,
        onCheckedChange = { onEvent(SettingsEvent.MangaDetailsThemeChanged(it)) },
        marks = marks,
    )
    SettingsSwitchRow(
        item = SettingsItems.descriptionImages,
        checked = state.isDescriptionImagesRendered,
        onCheckedChange = { onEvent(SettingsEvent.DescriptionImagesChanged(it)) },
        marks = marks,
    )
    SettingsSwitchRow(
        item = SettingsItems.chapterMissingWarnings,
        checked = state.isChapterMissingWarningShown,
        onCheckedChange = { onEvent(SettingsEvent.ChapterMissingWarningsChanged(it)) },
        marks = marks,
    )
}

// Plain functions, not composables: the label lists would make a composable's parameters unstable.
private fun indexChoice(
    labels: List<String>,
    selected: Int,
    default: Int,
) = SettingsChoice(
    options = labels,
    selectedIndex = selected.coerceIn(minimumValue = 0, maximumValue = labels.lastIndex),
    defaultIndex = default,
)

@Preview
@Composable
private fun SettingsLibraryPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsLibraryContent(
            state =
                SettingsUiState(
                    library =
                        SettingsLibraryState(
                            isRemovingArticles = true,
                            categories = listOf(SettingsLibraryCategory(id = 1, name = "Reading")),
                        ),
                    modifiedKeys = setOf(SettingsItems.removeArticles.key),
                ),
            onEvent = {},
            onBack = {},
        )
    }
}
