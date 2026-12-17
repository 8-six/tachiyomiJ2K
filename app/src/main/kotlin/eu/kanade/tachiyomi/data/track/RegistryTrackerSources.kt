package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.tracking.state.TrackerSources

/** The installed sources by class name, which is how enhanced trackers know their source (D-154). */
class RegistryTrackerSources(
    private val registry: SourceRegistry,
) : TrackerSources {
    override fun className(sourceId: Long): String? = registry.get(sourceId)?.run { javaClass.name }

    override fun installedClassNames(): Set<String> = registry.sources.mapTo(mutableSetOf()) { it.javaClass.name }
}
