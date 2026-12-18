package eu.kanade.tachiyomi.feature.more.screens

/** What each More entry does; the app maps them to its routes, the help page and the incognito preference. */
data class MoreActions(
    val onIncognitoChange: (Boolean) -> Unit,
    val onDownloadsClick: () -> Unit,
    val onCategoriesClick: () -> Unit,
    val onStatisticsClick: () -> Unit,
    val onSettingsClick: () -> Unit,
    val onAboutClick: () -> Unit,
    val onHelpClick: () -> Unit,
)
