package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.domain.WorkKey

fun MigrationUiState.reduce(event: MigrationEvent): MigrationUiState =
    when (event) {
        is MigrationEvent.Loaded -> {
            copy(
                isLoading = false,
                isMissing = false,
                work = event.work,
                libraryRows = event.libraryRows,
                query = event.work.title,
            )
        }

        MigrationEvent.Missing -> {
            MigrationUiState(isLoading = false, isMissing = true)
        }

        is MigrationEvent.Online -> {
            reduceOnline(event)
        }

        is MigrationEvent.PageOpened -> {
            if (isApplying) this else copy(page = event.page)
        }

        is MigrationEvent.Plan -> {
            reducePlan(event)
        }

        is MigrationEvent.Apply -> {
            reduceApply(event)
        }

        is MigrationEvent.QueryChanged -> {
            copy(query = event.query)
        }

        is MigrationEvent.OptionsLoaded -> {
            copy(options = event.options)
        }

        is MigrationEvent.Options -> {
            reduceOptions(event.event)
        }
    }

private fun MigrationUiState.reducePlan(event: MigrationEvent.Plan): MigrationUiState =
    when (event) {
        is MigrationEvent.DestinationSelected -> {
            select(event.destination)
        }

        MigrationEvent.PlanRetried -> {
            if (destination == null) this else copy(isPlanning = true, error = null)
        }

        is MigrationEvent.PlanBuilt -> {
            copy(isPlanning = false, plan = event.plan, destination = event.destination ?: destination, error = null)
        }

        is MigrationEvent.PlanRejected -> {
            copy(isPlanning = false, plan = null, error = event.error)
        }
    }

private fun MigrationUiState.select(key: WorkKey): MigrationUiState {
    val row = (onlineRows + libraryRows).firstOrNull { candidate -> candidate.key == key }

    return if (row == null || isApplying) {
        this
    } else {
        copy(
            page = MigrationPage.WORKS,
            destination = row.toSide(),
            isPlanning = true,
            plan = null,
            error = null,
        )
    }
}

private fun MigrationUiState.reduceApply(event: MigrationEvent.Apply): MigrationUiState =
    when (event) {
        is MigrationEvent.ConfirmRequested -> copy(confirming = event.mode.takeIf { isReady })
        MigrationEvent.ConfirmDismissed -> copy(confirming = null)
        MigrationEvent.ApplyRequested -> copy(isApplying = isReady && confirming != null, confirming = null)
        is MigrationEvent.Applied -> copy(isApplying = false, receipt = event.receipt)
        is MigrationEvent.ApplyFailed -> copy(isApplying = false, error = event.error)
    }

private fun MigrationUiState.reduceOptions(event: MigrationOptionsEvent): MigrationUiState {
    val next = copy(options = options.reduce(event))
    val isPlannedAgain = event is MigrationOptionsEvent.FlagToggled && destination != null

    return if (isPlannedAgain) next.copy(isPlanning = true, error = null) else next
}

private fun MigrationUiState.reduceOnline(event: MigrationEvent.Online): MigrationUiState =
    when (event) {
        is MigrationEvent.OnlineLoaded -> {
            copy(
                onlineRows = event.rows,
                isSearching = false,
                hasSearchFailed = false,
                failedSources = event.failedSources,
            )
        }

        MigrationEvent.OnlineFailed -> {
            copy(onlineRows = emptyList(), isSearching = false, hasSearchFailed = true, failedSources = 0)
        }

        MigrationEvent.StartClicked -> {
            if (options.isStartAvailable) {
                searching().copy(
                    page = MigrationPage.WORKS,
                    destination = null,
                    plan = null,
                    isPlanning = false,
                    error = null,
                )
            } else {
                this
            }
        }

        MigrationEvent.QuerySubmitted -> {
            searching()
        }
    }

private fun MigrationUiState.searching(): MigrationUiState =
    copy(onlineRows = emptyList(), isSearching = true, hasSearchFailed = false, failedSources = 0)
