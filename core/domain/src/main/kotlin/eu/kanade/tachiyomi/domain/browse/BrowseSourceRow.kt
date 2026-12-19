package eu.kanade.tachiyomi.domain.browse

/** [isShowingLanguage] means the UI shows "name (LANG)", with the language upper-cased, as J2K does. */
data class BrowseSourceRow(
    val source: BrowseSource,
    val isPinned: Boolean,
    val isShowingLanguage: Boolean,
)
