package eu.kanade.tachiyomi.core.track.kitsu

/** Where Kitsu and its Algolia search index answer. The defaults are J2K's; tests point them at a local server. */
data class KitsuEndpoints(
    val baseUrl: String = "https://kitsu.io/api/edge/",
    val loginUrl: String = "https://kitsu.io/api/oauth/token",
    val algoliaKeyUrl: String = "https://kitsu.io/api/edge/algolia-keys/media/",
    val algoliaUrl: String = "https://AWQO5J657S-dsn.algolia.net/1/indexes/production_media/query/",
)
