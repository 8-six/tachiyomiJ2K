package eu.kanade.tachiyomi.feature.tracking.state

/** The installed sources as enhanced trackers see them: by class name, which is what they accept. */
interface TrackerSources {
    /** The class name of the installed source [sourceId], or null when it is not installed. */
    fun className(sourceId: Long): String?

    fun installedClassNames(): Set<String>
}
