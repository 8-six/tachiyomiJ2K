package eu.kanade.tachiyomi.data.migration

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.feature.browse.state.BrowseSourceIcons
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourceIcons
import kotlinx.coroutines.flow.Flow

/** The migration source list shows the same repository icons as Browse. */
@Inject
@ContributesBinding(AppScope::class)
class BrowseMigrationSourceIcons(
    browseIcons: BrowseSourceIcons,
) : MigrationSourceIcons {
    override val icons: Flow<Map<Long, String>> = browseIcons.icons
}
