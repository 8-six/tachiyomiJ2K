package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences

/** The preferences of the Library page. */
internal class SettingsLibraryBindings(
    private val preferences: Preferences,
) {
    val bound: List<Preference<*>> =
        with(preferences) {
            listOf(
                removeArticles(),
                chapterNameFormat(),
                autoReread(),
                smartScanlatorMerge(),
                showLibrarySearchSuggestions(),
                markDuplicateReadChapterAsRead(),
                includeSubcategoryManga(),
                defaultCategory(),
                showAllCategoriesWhenSearchingSingleCategory(),
                showEmptyCategoriesWhileFiltering(),
                collapsedDynamicAtBottom(),
                libraryUpdateInterval(),
                libraryUpdateDeviceRestriction(),
                libraryUpdateMangaRestriction(),
                libraryUpdateCategories(),
                refreshCoversToo(),
                webhookEnabled(),
                webhookUrl(),
            )
        }

    /**
     * Preferences a row edits beside its own key: the categories row also holds the excluded categories, so it is
     * changed when either set is and restores both.
     */
    val linked: Map<String, Preference<*>> =
        mapOf(preferences.libraryUpdateCategories().key() to preferences.libraryUpdateCategoriesExclude())

    fun load(): SettingsLibraryState =
        with(preferences) {
            SettingsLibraryState(
                isRemovingArticles = removeArticles().get(),
                chapterNameFormat = chapterNameFormat().get(),
                autoReread = autoReread().get(),
                isSmartScanlatorMerge = smartScanlatorMerge().get(),
                isSearchSuggestionsShown = showLibrarySearchSuggestions().get(),
                markDuplicateRead = markDuplicateReadChapterAsRead().get(),
                isSubcategoryIncluded = includeSubcategoryManga().get(),
                defaultCategory = defaultCategory().get(),
                isSearchInAllCategories = showAllCategoriesWhenSearchingSingleCategory().get(),
                isEmptyCategoryShownInFilter = showEmptyCategoriesWhileFiltering().get(),
                isDynamicCollapsedAtBottom = collapsedDynamicAtBottom().get(),
                updateInterval = libraryUpdateInterval().get(),
                updateDeviceRestrictions = libraryUpdateDeviceRestriction().get(),
                updateEntryRestrictions = libraryUpdateMangaRestriction().get(),
                updateCategories = libraryUpdateCategories().get(),
                updateCategoriesExcluded = libraryUpdateCategoriesExclude().get(),
                isRefreshingCovers = refreshCoversToo().get(),
                isWebhookEnabled = webhookEnabled().get(),
                webhookUrl = webhookUrl().get(),
            )
        }

    fun persist(event: SettingsEvent.Library) {
        with(preferences) {
            when (event) {
                is SettingsEvent.RemoveArticlesChanged -> removeArticles().set(event.isEnabled)
                is SettingsEvent.ChapterNameFormatChanged -> chapterNameFormat().set(event.value)
                is SettingsEvent.AutoRereadChanged -> autoReread().set(event.value)
                is SettingsEvent.SmartScanlatorMergeChanged -> smartScanlatorMerge().set(event.isEnabled)
                is SettingsEvent.SearchSuggestionsChanged -> persistSearchSuggestions(event.isEnabled)
                is SettingsEvent.MarkDuplicateReadChanged -> markDuplicateReadChapterAsRead().set(event.values)
                is SettingsEvent.SubcategoryIncludedChanged -> includeSubcategoryManga().set(event.isEnabled)
                is SettingsEvent.DefaultCategoryChanged -> defaultCategory().set(event.value)
                is SettingsEvent.LibraryCategories -> persistCategories(event)
                is SettingsEvent.LibraryUpdate -> persistUpdate(event)
            }
        }
    }

    private fun persistCategories(event: SettingsEvent.LibraryCategories) {
        with(preferences) {
            when (event) {
                is SettingsEvent.SearchInAllCategoriesChanged -> {
                    showAllCategoriesWhenSearchingSingleCategory().set(event.isEnabled)
                }

                is SettingsEvent.EmptyCategoriesInFilterChanged -> {
                    showEmptyCategoriesWhileFiltering().set(event.isEnabled)
                }

                is SettingsEvent.DynamicCollapsedAtBottomChanged -> {
                    collapsedDynamicAtBottom().set(event.isEnabled)
                }
            }
        }
    }

    // The library update scheduler watches the interval and restrictions, so writing them reschedules the job.
    private fun persistUpdate(event: SettingsEvent.LibraryUpdate) {
        with(preferences) {
            when (event) {
                is SettingsEvent.UpdateIntervalChanged -> {
                    libraryUpdateInterval().set(event.hours)
                }

                is SettingsEvent.UpdateDeviceRestrictionsChanged -> {
                    libraryUpdateDeviceRestriction().set(event.values)
                }

                is SettingsEvent.UpdateEntryRestrictionsChanged -> {
                    libraryUpdateMangaRestriction().set(event.values)
                }

                is SettingsEvent.RefreshCoversChanged -> {
                    refreshCoversToo().set(event.isEnabled)
                }

                is SettingsEvent.WebhookChanged -> {
                    webhookEnabled().set(event.isEnabled)
                }

                is SettingsEvent.WebhookUrlChanged -> {
                    if (event.url.isBlank()) webhookUrl().delete() else webhookUrl().set(event.url)
                }

                is SettingsEvent.UpdateCategoriesChanged -> {
                    libraryUpdateCategories().set(event.included - event.excluded)
                    libraryUpdateCategoriesExclude().set(event.excluded)
                }
            }
        }
    }

    // J2K drops the shown suggestion with the switch, so the library stops showing it at once.
    private fun persistSearchSuggestions(isEnabled: Boolean) {
        preferences.showLibrarySearchSuggestions().set(isEnabled)

        if (!isEnabled) {
            preferences.librarySearchSuggestion().set("")
        }
    }
}
