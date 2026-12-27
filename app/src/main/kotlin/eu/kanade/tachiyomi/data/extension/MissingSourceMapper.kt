package eu.kanade.tachiyomi.data.extension

import eu.kanade.tachiyomi.core.data.migration.MigrationLibraryWork
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.extension.AvailableExtension
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionKind
import eu.kanade.tachiyomi.feature.extensions.state.MissingSource

/** Groups the library's works that have no source by the source they came from. */
internal object MissingSourceMapper {
    /** [blockedPackages] are on the device but not running, so the extension list already asks about them. */
    fun sources(
        works: List<MigrationLibraryWork>,
        available: List<AvailableExtension>,
        blockedPackages: Set<String>,
    ): List<MissingSource> {
        val offers =
            available
                .flatMap { extension -> extension.sources.map { source -> source.id to extension } }
                .toMap()

        return works
            .filter { work -> work.sourceName == null }
            .groupBy { work -> work.key.sourceId }
            .filterKeys { id -> offers[id]?.pkgName !in blockedPackages }
            .map { (id, lost) ->
                val offer = offers[id]
                val name = lost.firstNotNullOfOrNull { work -> work.savedSourceName }

                MissingSource(
                    id = id,
                    name = name ?: offer?.name ?: id.toString(),
                    works = lost.map { work -> work.key },
                    kind = if (lost.first().kind == MediaKind.NOVEL) ExtensionKind.NOVEL else ExtensionKind.MANGA,
                    iconUrl = offer?.iconUrl,
                    isNsfw = offer?.isNsfw == true,
                )
            }
    }
}
