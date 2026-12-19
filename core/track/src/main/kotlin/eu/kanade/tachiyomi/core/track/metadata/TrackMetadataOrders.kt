package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions

/**
 * The ordered settings of J2K's tracker details, decoded from their stored [OrderedSelection] values. Before the user
 * saves an order, each falls back to the single choice J2K had before it, as J2K's `TrackPreferences` does.
 */
object TrackMetadataOrders {
    /** The trackers asked for details when the user has no preference: the ones with the most data first. */
    val TRACKER_PRIORITY: List<Int> =
        listOf(
            TrackerIds.MANGABAKA,
            TrackerIds.COMICK,
            TrackerIds.ANILIST,
            TrackerIds.MANGA_UPDATES,
            TrackerIds.MYANIMELIST,
            TrackerIds.KITSU,
            TrackerIds.SHIKIMORI,
            TrackerIds.BANGUMI,
            TrackerIds.HIKKA,
        )

    /**
     * The trackers for details in order, keyed by id. Until saved, [preferred] (J2K's preferred tracker) comes first
     * and [isEnabled] (J2K's per-tracker switch) says which are on.
     */
    fun trackers(
        value: String,
        preferred: Int? = null,
        isEnabled: (Int) -> Boolean = { true },
    ): List<OrderedSelection.Item> {
        val keys = TRACKER_PRIORITY.map(Int::toString)

        return OrderedSelection.decode(
            value = value,
            all = keys,
            defaults =
                OrderedSelection.Defaults(
                    order = listOfNotNull(preferred?.toString()) + keys,
                    enabled = TRACKER_PRIORITY.filter(isEnabled).map(Int::toString).toSet(),
                ),
        )
    }

    /** The title styles of AniList, MyAnimeList, Kitsu and Bangumi; until saved, the order [style] stands for. */
    fun titles(
        value: String,
        style: String = MetadataOptions.TITLE_AUTO,
    ): List<OrderedSelection.Item> {
        val all = MetadataOptions.orderFor(MetadataOptions.TITLE_AUTO)

        return OrderedSelection.decode(
            value = value,
            all = all,
            defaults = OrderedSelection.Defaults(order = MetadataOptions.orderFor(style), enabled = all.toSet()),
        )
    }

    /** MangaBaka's title languages; until saved, J2K's older single [language] first. */
    fun mangaBakaTitles(
        value: String,
        language: String? = null,
    ): List<OrderedSelection.Item> {
        val defaults = MangaBakaMetadataOptions.DEFAULT_TITLE_LANGUAGES

        return OrderedSelection.decode(
            value = value,
            all = MangaBakaMetadataOptions.TITLE_CHOICES,
            defaults =
                OrderedSelection.Defaults(
                    order = listOfNotNull(language) + defaults,
                    enabled = defaults.toSet() + listOfNotNull(language),
                ),
        )
    }

    /** MangaBaka's cover languages, all off by default (any language); until saved, J2K's older single [language]. */
    fun mangaBakaCoverLanguages(
        value: String,
        language: String? = null,
    ): List<OrderedSelection.Item> {
        val all = MangaBakaMetadataOptions.COVER_LANGUAGE_CHOICES

        return OrderedSelection.decode(
            value = value,
            all = all,
            defaults =
                OrderedSelection
                    .Defaults(order = listOfNotNull(language) + all, enabled = setOfNotNull(language)),
        )
    }

    /** The keys that are on, first to last. */
    fun enabledKeys(items: List<OrderedSelection.Item>): List<String> = items.filter { it.isEnabled }.map { it.key }
}
