package eu.kanade.tachiyomi.feature.reader.manga.state

internal fun MangaReaderUiState.reduceAutomation(event: MangaReaderAutomationEvent): MangaReaderUiState =
    when (event) {
        is MangaReaderEvent.AutomationSettingChanged -> {
            copy(settings = settings.with(event.change))
        }

        MangaReaderEvent.AutomationToggled -> {
            val isStarting = !isAutomationRunning && canStartAutomation()

            // The pages move by themselves from here, so the menu gets out of their way.
            copy(isAutomationRunning = isStarting, isMenuVisible = isMenuVisible && !isStarting)
        }

        MangaReaderEvent.AutomationStopped -> {
            if (isAutomationRunning) copy(isAutomationRunning = false) else this
        }
    }

private fun MangaReaderUiState.canStartAutomation(): Boolean =
    !isLoading && error == null && pages.isNotEmpty() && !isAtEndOfReader

// J2K flashes on the first page change and then on every interval-th one, counting only while the flash is on.
internal fun MangaReaderUiState.withPageChangeFlash(): MangaReaderUiState {
    val interval = settings.flashPageInterval.coerceAtLeast(1)
    val isFlashing = flashCount % interval == 0
    val next =
        ReaderFlash(
            id = (flash?.id ?: 0L) + 1L,
            color = settings.flashColor,
            durationMillis = settings.flashDurationMillis,
        )

    return when {
        !settings.isFlashOnPageChange -> this
        isFlashing -> copy(flashCount = flashCount + 1, flash = next)
        else -> copy(flashCount = flashCount + 1)
    }
}
