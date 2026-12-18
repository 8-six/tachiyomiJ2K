package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.track.metadata.OrderedSelection
import eu.kanade.tachiyomi.core.track.metadata.TrackMetadataOrders

/** Decodes each [TrackerDetailsOrder] from its stored value and J2K's older single choices. */
internal object TrackerDetailsOrders {
    /** The older choices that seed an order until the user saves one. */
    data class Legacy(
        val preferredTracker: Int? = null,
        val isTrackerEnabled: (Int) -> Boolean = { true },
        val titleStyle: String? = null,
        val mangaBakaTitleLanguage: String? = null,
        val mangaBakaCoverLanguage: String? = null,
    )

    fun decode(
        order: TrackerDetailsOrder,
        value: String,
        legacy: Legacy = Legacy(),
    ): List<OrderedSelection.Item> =
        when (order) {
            TrackerDetailsOrder.TRACKERS -> {
                TrackMetadataOrders.trackers(
                    value = value,
                    preferred = legacy.preferredTracker,
                    isEnabled = legacy.isTrackerEnabled,
                )
            }

            TrackerDetailsOrder.TITLES -> {
                legacy.titleStyle
                    ?.let { TrackMetadataOrders.titles(value = value, style = it) }
                    ?: TrackMetadataOrders.titles(value = value)
            }

            TrackerDetailsOrder.MANGABAKA_TITLES -> {
                TrackMetadataOrders.mangaBakaTitles(value = value, language = legacy.mangaBakaTitleLanguage)
            }

            TrackerDetailsOrder.MANGABAKA_COVER_LANGUAGES -> {
                TrackMetadataOrders.mangaBakaCoverLanguages(value = value, language = legacy.mangaBakaCoverLanguage)
            }
        }

    fun defaults(legacy: Legacy = Legacy()): Map<TrackerDetailsOrder, List<OrderedSelection.Item>> =
        TrackerDetailsOrder.entries.associateWith { decode(order = it, value = "", legacy = legacy) }
}
