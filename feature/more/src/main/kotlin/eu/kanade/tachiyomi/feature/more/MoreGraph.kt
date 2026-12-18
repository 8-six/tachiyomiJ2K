package eu.kanade.tachiyomi.feature.more

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import eu.kanade.tachiyomi.feature.more.state.MoreViewModel
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsViewModel
import eu.kanade.tachiyomi.feature.more.state.StatsViewModel

/** Merged into the app graph; the navigation entries read the ViewModels from it. */
@ContributesTo(AppScope::class)
interface MoreGraph {
    val moreViewModel: MoreViewModel
    val statsViewModel: StatsViewModel
    val statsDetailsViewModel: StatsDetailsViewModel
}
