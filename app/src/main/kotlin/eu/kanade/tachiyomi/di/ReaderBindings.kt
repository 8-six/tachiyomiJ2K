package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import eu.kanade.tachiyomi.data.download.downloadSourceName
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderSourceNames

@BindingContainer
@ContributesTo(AppScope::class)
object ReaderBindings {
    @Provides
    fun provideReaderSourceNames(registry: SourceRegistry): ReaderSourceNames =
        ReaderSourceNames { sourceId -> downloadSourceName(registry = registry, sourceId = sourceId) }
}
