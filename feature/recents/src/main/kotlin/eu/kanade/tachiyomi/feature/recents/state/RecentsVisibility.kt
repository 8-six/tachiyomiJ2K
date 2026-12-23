package eu.kanade.tachiyomi.feature.recents.state

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Whether a screen is showing a list of Recents. The lists are read again on every write, such as each page the reader
 * saves, so nothing is read while no screen shows one. It counts as shown until a screen has said otherwise.
 */
internal class RecentsVisibility {
    private val screens = MutableStateFlow<Int?>(null)

    val shown: Flow<Boolean> = screens.map { count -> count == null || count > 0 }.distinctUntilChanged()

    fun enter() = screens.update { count -> (count ?: 0) + 1 }

    fun leave() = screens.update { count -> ((count ?: 0) - 1).coerceAtLeast(0) }
}
