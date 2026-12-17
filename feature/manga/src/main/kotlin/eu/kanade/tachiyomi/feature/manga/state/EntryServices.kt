package eu.kanade.tachiyomi.feature.manga.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.preferences.Preferences

/** What the details screen's actions reach beyond the library: chapters, categories, settings, downloads, the web. */
@Inject
data class EntryServices(
    val chapters: ChapterRepository,
    val categories: CategoryRepository,
    val preferences: Preferences,
    val downloads: EntryDownloads,
    val links: EntryLinks,
    val refresher: EntryRefresher,
)
