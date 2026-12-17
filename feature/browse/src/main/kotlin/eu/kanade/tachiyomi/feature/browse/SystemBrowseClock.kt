package eu.kanade.tachiyomi.feature.browse

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject

@Inject
@ContributesBinding(AppScope::class)
class SystemBrowseClock : BrowseClock {
    override fun now(): Long = System.currentTimeMillis()
}
