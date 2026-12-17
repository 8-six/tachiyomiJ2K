package eu.kanade.tachiyomi.data.extension

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.feature.extensions.state.RepoCheck
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * The last read of each repository since the app started, by index URL. The extension manager keeps no history of
 * its reads, so the repositories screen learns them from here.
 */
@Inject
@SingleIn(AppScope::class)
class RepoChecks {
    private val _checks = MutableStateFlow(emptyMap<String, RepoCheck>())

    val checks: StateFlow<Map<String, RepoCheck>> = _checks.asStateFlow()

    fun record(checks: Map<String, RepoCheck>) {
        _checks.update { current -> current + checks }
    }

    fun forget(url: String) {
        _checks.update { current -> current - url }
    }
}
