package eu.kanade.tachiyomi.data.download

import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.local.LocalSourceStrings

internal fun downloadSourceName(
    registry: SourceRegistry,
    sourceId: Long,
): String? =
    when (sourceId) {
        LocalSource.ID -> LocalSourceStrings().sourceName
        MERGED_SOURCE_ID -> MERGED_DOWNLOAD_FOLDER
        else -> registry.get(sourceId)?.name
    }

// A merged work is in no registry; a fixed name keeps its download folder the same in every language.
private const val MERGED_DOWNLOAD_FOLDER = "Merged source"
