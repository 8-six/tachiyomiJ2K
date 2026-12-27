package eu.kanade.tachiyomi.feature.extensions.state

import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeMissingSources(
    initial: List<MissingSource> = emptyList(),
) : MissingSources {
    override val sources = MutableStateFlow(initial)
}
