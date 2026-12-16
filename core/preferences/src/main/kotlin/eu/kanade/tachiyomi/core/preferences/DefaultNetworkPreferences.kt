package eu.kanade.tachiyomi.core.preferences

@Suppress("TooManyFunctions") // One accessor per J2K preference key in this category.
internal class DefaultNetworkPreferences(
    private val store: PreferenceStore,
    private val defaults: PreferenceDefaults,
) : NetworkPreferences {
    override fun dohProvider(): Preference<Int> = store.getInt(PreferenceKeys.DOH_PROVIDER, -1)

    override fun defaultUserAgent(): Preference<String> =
        store.getString(
            key = "default_user_agent",
            defaultValue = defaults.defaultUserAgent,
        )

    override fun flareSolverrEnabled(): Preference<Boolean> = store.getBoolean("flaresolverr_enabled", false)

    override fun flareSolverrUrl(): Preference<String> =
        store.getString(
            key = "flaresolverr_url",
            defaultValue = "http://localhost:8191",
        )

    override fun flareSolverrTimeout(): Preference<Int> =
        store.getInt(
            "flaresolverr_timeout",
            PreferenceNumbers.FLARESOLVERR_TIMEOUT_SECONDS,
        )

    override fun sourceCategories(): Preference<String> =
        store.getString(
            key = "source_categories",
            defaultValue = "{}",
        )

    override fun globalSearchSourceCategory(): Preference<String> =
        store.getString(
            key = "global_search_source_category",
            defaultValue = "",
        )

    override fun browseSourceCategory(): Preference<String> =
        store.getString(
            key = "browse_source_category",
            defaultValue = "",
        )
}
