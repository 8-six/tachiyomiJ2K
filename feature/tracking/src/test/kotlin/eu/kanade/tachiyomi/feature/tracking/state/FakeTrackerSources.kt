package eu.kanade.tachiyomi.feature.tracking.state

internal class FakeTrackerSources(
    var classNames: Map<Long, String> = emptyMap(),
) : TrackerSources {
    override fun className(sourceId: Long): String? = classNames[sourceId]

    override fun installedClassNames(): Set<String> = classNames.values.toSet()
}
