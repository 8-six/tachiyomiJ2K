package eu.kanade.tachiyomi.domain.catalog

fun CatalogState.reduce(event: CatalogEvent): CatalogState =
    when (event) {
        is CatalogEvent.RequestChanged -> {
            reset(request = event.request)
        }

        CatalogEvent.RefreshRequested -> {
            reset(request = request)
        }

        CatalogEvent.NextPageRequested -> {
            nextPage()
        }

        CatalogEvent.RetryRequested -> {
            retry()
        }

        is CatalogEvent.PageLoaded -> {
            pageLoaded(page = event.page, result = event.result)
        }

        is CatalogEvent.PageFailed -> {
            pageFailed(event)
        }

        is CatalogEvent.LibraryChanged -> {
            copy(
                entries =
                    entries.map { entry ->
                        entry.copy(isInLibrary = entry.item.key in event.keys)
                    },
                libraryKeys = event.keys,
            )
        }
    }

private fun CatalogState.reset(request: CatalogRequest): CatalogState =
    copy(
        request = request,
        entries = emptyList(),
        loadedPage = 0,
        hasMore = true,
        load = CatalogLoad.Loading(page = 1),
    )

private fun CatalogState.nextPage(): CatalogState {
    val isNextPageAllowed = load is CatalogLoad.Idle && hasMore && loadedPage > 0

    if (!isNextPageAllowed) return this

    return copy(load = CatalogLoad.Loading(page = loadedPage + 1))
}

private fun CatalogState.retry(): CatalogState {
    val failed = load as? CatalogLoad.Failed ?: return this

    return copy(load = CatalogLoad.Loading(page = failed.page))
}

private fun CatalogState.pageLoaded(
    page: Int,
    result: CatalogPage,
): CatalogState {
    val loading = load as? CatalogLoad.Loading

    if (loading?.page != page) return this

    val knownKeys = entries.mapTo(mutableSetOf()) { entry -> entry.item.key }
    val addedEntries =
        result.items.mapNotNull { item ->
            if (knownKeys.add(item.key)) {
                CatalogEntry(item = item, isInLibrary = item.key in libraryKeys)
            } else {
                null
            }
        }

    return copy(
        entries = entries + addedEntries,
        loadedPage = page,
        hasMore = result.hasMore,
        load = CatalogLoad.Idle,
    )
}

private fun CatalogState.pageFailed(event: CatalogEvent.PageFailed): CatalogState {
    val loading = load as? CatalogLoad.Loading

    if (loading?.page != event.page) return this

    return copy(load = CatalogLoad.Failed(page = event.page, message = event.message, webIssue = event.webIssue))
}
