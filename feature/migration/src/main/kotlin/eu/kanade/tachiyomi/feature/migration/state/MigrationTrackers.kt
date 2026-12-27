package eu.kanade.tachiyomi.feature.migration.state

/** Names the trackers a migration carries, which the plan knows by id. The app module implements it. */
interface MigrationTrackers {
    fun name(syncId: Int): String?

    object None : MigrationTrackers {
        override fun name(syncId: Int): String? = null
    }
}
