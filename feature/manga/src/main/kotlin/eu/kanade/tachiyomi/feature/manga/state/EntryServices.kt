package eu.kanade.tachiyomi.feature.manga.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.track.TrackProgressSync

/** What the details screen's actions reach beyond the library: chapters, categories, settings, downloads, the web. */
@Inject
@Suppress("LongParameterList") // Metro injects the screen's collaborators as one holder.
data class EntryServices(
    val chapters: ChapterRepository,
    val categories: CategoryRepository,
    val preferences: Preferences,
    val downloads: EntryDownloads,
    val links: EntryLinks,
    val refresher: EntryRefresher,
    val tracking: TrackProgressSync,
    val epub: EntryEpubExport,
    val localFiles: EntryLocalFiles,
    val metadata: EntryMetadata,
    val pictures: EntryPictures,
)
