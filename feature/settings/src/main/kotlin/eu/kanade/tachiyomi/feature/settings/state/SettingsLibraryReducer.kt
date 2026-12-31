package eu.kanade.tachiyomi.feature.settings.state

@Suppress("CyclomaticComplexMethod") // Each Library row maps to its own branch.
internal fun SettingsLibraryState.reduce(event: SettingsEvent.Library): SettingsLibraryState =
    when (event) {
        is SettingsEvent.RemoveArticlesChanged -> {
            copy(isRemovingArticles = event.isEnabled)
        }

        is SettingsEvent.ChapterNameFormatChanged -> {
            copy(chapterNameFormat = event.value)
        }

        is SettingsEvent.AutoRereadChanged -> {
            copy(autoReread = event.value)
        }

        is SettingsEvent.SmartScanlatorMergeChanged -> {
            copy(isSmartScanlatorMerge = event.isEnabled)
        }

        is SettingsEvent.SearchSuggestionsChanged -> {
            copy(isSearchSuggestionsShown = event.isEnabled)
        }

        is SettingsEvent.MarkDuplicateReadChanged -> {
            copy(markDuplicateRead = event.values)
        }

        is SettingsEvent.SubcategoryIncludedChanged -> {
            copy(isSubcategoryIncluded = event.isEnabled)
        }

        is SettingsEvent.DefaultCategoryChanged -> {
            copy(defaultCategory = event.value)
        }

        is SettingsEvent.SearchInAllCategoriesChanged -> {
            copy(isSearchInAllCategories = event.isEnabled)
        }

        is SettingsEvent.EmptyCategoriesInFilterChanged -> {
            copy(isEmptyCategoryShownInFilter = event.isEnabled)
        }

        is SettingsEvent.DynamicCollapsedAtBottomChanged -> {
            copy(isDynamicCollapsedAtBottom = event.isEnabled)
        }

        is SettingsEvent.UpdateIntervalChanged -> {
            copy(updateInterval = event.hours)
        }

        is SettingsEvent.UpdateDeviceRestrictionsChanged -> {
            copy(updateDeviceRestrictions = event.values)
        }

        is SettingsEvent.UpdateEntryRestrictionsChanged -> {
            copy(updateEntryRestrictions = event.values)
        }

        is SettingsEvent.RefreshCoversChanged -> {
            copy(isRefreshingCovers = event.isEnabled)
        }

        is SettingsEvent.WebhookChanged -> {
            copy(isWebhookEnabled = event.isEnabled)
        }

        is SettingsEvent.WebhookUrlChanged -> {
            copy(webhookUrl = event.url.takeUnless { it.isBlank() }.orEmpty())
        }

        // J2K's tri-state list: a category sits in at most one of the two sets.
        is SettingsEvent.UpdateCategoriesChanged -> {
            copy(updateCategories = event.included - event.excluded, updateCategoriesExcluded = event.excluded)
        }
    }
