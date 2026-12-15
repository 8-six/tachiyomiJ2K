package eu.kanade.tachiyomi.data.download

import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.local.LocalSourceStrings

internal fun downloadSourceName(
    registry: SourceRegistry,
    sourceId: Long,
): String? =
    if (sourceId == LocalSource.ID) {
        LocalSourceStrings().sourceName
    } else {
        registry.get(sourceId)?.name
    }
