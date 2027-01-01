package eu.kanade.tachiyomi.di

import android.app.Application
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.download.downloadSourceName
import eu.kanade.tachiyomi.data.reader.ReaderDiskCache
import eu.kanade.tachiyomi.data.track.isIncognitoFor
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.browse.state.BrowseSources
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderSourceNames
import java.io.File

@BindingContainer
@ContributesTo(AppScope::class)
object ReaderBindings {
    // J2K's folder, so an update from it reuses or replaces what it left there.
    private const val CHAPTER_CACHE_DIR = "chapter_disk_cache"

    @Provides
    fun provideReaderSourceNames(registry: SourceRegistry): ReaderSourceNames =
        ReaderSourceNames { sourceId -> downloadSourceName(registry = registry, sourceId = sourceId) }

    // One per process, since each one tracks the files of its folder by itself.
    @Provides
    @SingleIn(AppScope::class)
    fun provideReaderDiskCache(
        application: Application,
        preferences: Preferences,
        sources: BrowseSources,
    ): ReaderDiskCache =
        ReaderDiskCache(
            folder = File(application.cacheDir, CHAPTER_CACHE_DIR),
            pagesAhead = { preferences.preloadSize().get() },
            isIncognito = { sourceId -> preferences.isIncognitoFor(sourceId = sourceId, sources = sources) },
        )
}
