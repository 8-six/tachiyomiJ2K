package eu.kanade.tachiyomi.feature.reader.manga.state

// J2K shows the zones when a viewer of a kind is first ever built, and again for each viewer that replaces another.
internal fun MangaReaderUiState.withTapZones(): MangaReaderUiState {
    val mode = readingMode

    if (mode == tapZonesMode || pages.isEmpty()) return this

    val isPaged = mode.isPaged
    val isPending = if (isPaged) settings.isPagerZonesIntroPending else settings.isStripZonesIntroPending
    val navigation =
        TapNavigation.forMode(
            navigationMode = if (isPaged) settings.pagerNavigation else settings.webtoonNavigation,
            readingMode = mode,
        )

    return copy(
        tapZonesMode = mode,
        isTapZonesShown = navigation.zones.isNotEmpty() && (isPending || tapZonesMode != null),
        settings =
            if (isPaged) {
                settings.copy(isPagerZonesIntroPending = false)
            } else {
                settings.copy(isStripZonesIntroPending = false)
            },
    )
}
