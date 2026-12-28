package eu.kanade.tachiyomi.core.preferences

@Suppress("TooManyFunctions") // One accessor per J2K preference key in this category.
internal class DefaultRecentsPreferences(
    private val store: PreferenceStore,
) : RecentsPreferences {
    override fun recentsViewType(): Preference<Int> = store.getInt("recents_view_type", 0)

    override fun showRecentsDownloads(): Preference<ShowRecentsDls> =
        store.getEnum(
            PreferenceKeys.SHOW_DLS_IN_RECENTS,
            ShowRecentsDls.All,
        )

    override fun showRecentsRemHistory(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.SHOW_REM_HISTORY_IN_RECENTS,
            true,
        )

    override fun showReadInAllRecents(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.SHOW_READ_IN_ALL_RECENTS,
            false,
        )

    override fun showUpdatedTime(): Preference<Boolean> = store.getBoolean(PreferenceKeys.SHOW_UPDATED_TIME, false)

    override fun sortFetchedTime(): Preference<Boolean> = store.getBoolean("sort_fetched_time", false)

    override fun recentsHiddenContent(): Preference<Set<String>> =
        store.getStringSet("recents_hidden_content", emptySet())

    override fun shownRecentsSwipeTutorial(): Preference<Boolean> = store.getBoolean("shown_recents_tutorial", false)

    override fun collapseGroupedUpdates(): Preference<Boolean> = store.getBoolean("group_chapters_updates", false)

    override fun groupChaptersHistory(): Preference<GroupType> =
        store.getEnum(
            "group_chapters_history_type",
            GroupType.ByWeek,
        )

    override fun collapseGroupedHistory(): Preference<Boolean> = store.getBoolean("collapse_group_history", true)

    override fun showTitleFirstInRecents(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.SHOW_TITLE_FIRST_IN_RECENTS,
            false,
        )

    override fun lastExtCheck(): Preference<Long> = store.getLong("last_ext_check", 0L)

    override fun lastAppCheck(): Preference<Long> = store.getLong("last_app_check", 0L)

    override fun checkForNightly(): Preference<Boolean> = store.getBoolean("check_for_nightly", true)

    override fun checkForBetas(): Preference<Boolean> = store.getBoolean("check_for_betas", false)

    override fun appShouldAutoUpdate(): Preference<Int> = store.getInt(PreferenceKeys.SHOULD_AUTO_UPDATE, 1)

    override fun autoUpdateExtensions(): Preference<Int> = store.getInt(PreferenceKeys.AUTO_UPDATE_EXTENSIONS, 1)

    override fun extensionInstaller(): Preference<Int> = store.getInt("extension_installer", 0)

    override fun useShizukuForExtensions(): Preference<Boolean> = store.getBoolean(PreferenceKeys.USE_SHIZUKU, false)
}
