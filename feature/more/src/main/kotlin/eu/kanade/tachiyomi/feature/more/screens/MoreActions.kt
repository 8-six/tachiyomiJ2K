package eu.kanade.tachiyomi.feature.more.screens

/** What each More entry does; the app maps them to its routes and the incognito preference. */
data class MoreActions(
    val onIncognitoChange: (Boolean) -> Unit,
    val onStatisticsClick: () -> Unit,
    val onSettingsClick: () -> Unit,
)
