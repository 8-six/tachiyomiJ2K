package eu.kanade.tachiyomi.data.shortcut

/** Which kinds of shortcut the user wants, from General settings. */
data class ShortcutOptions(
    val isSeriesShown: Boolean,
    val isSourcesShown: Boolean,
)
