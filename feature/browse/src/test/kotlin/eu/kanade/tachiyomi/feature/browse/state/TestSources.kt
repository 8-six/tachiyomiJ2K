package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.browse.BrowseSource

internal val MANGADEX =
    BrowseSource(
        id = 1L,
        name = "MangaDex",
        language = "en",
        isLatestSupported = true,
        repository = "https://repo.example/index.min.json",
    )

internal val BATO =
    BrowseSource(id = 2L, name = "Bato", language = "en", repository = "https://other.example/index.min.json")

internal val ROYAL_ROAD =
    BrowseSource(
        id = 3L,
        name = "Royal Road",
        language = "en",
        kind = MediaKind.NOVEL,
        isLatestSupported = true,
        repository = "https://plugins.example/plugins.min.json",
    )

internal val LECTOR =
    BrowseSource(id = 4L, name = "Lector", language = "es", repository = "https://repo.example/index.min.json")

internal val LOCAL =
    BrowseSource(id = 0L, name = "Local source", language = "other", isLocal = true, isLatestSupported = true)
