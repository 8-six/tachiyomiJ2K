package eu.kanade.tachiyomi.feature.browse.state

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeBrowseSourceIcons(
    initial: Map<Long, String> = emptyMap(),
) : BrowseSourceIcons {
    override val icons: Flow<Map<Long, String>> = MutableStateFlow(initial)
}
