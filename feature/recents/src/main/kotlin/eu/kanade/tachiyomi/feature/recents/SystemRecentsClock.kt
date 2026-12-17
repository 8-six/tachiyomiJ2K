package eu.kanade.tachiyomi.feature.recents

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import java.time.ZoneId

@Inject
@ContributesBinding(AppScope::class)
class SystemRecentsClock : RecentsClock {
    override fun now(): Long = System.currentTimeMillis()

    override fun zone(): ZoneId = ZoneId.systemDefault()
}
