@file:Suppress("OVERRIDE_DEPRECATION") // Deprecated API members stay for binary compatibility with extensions.

package eu.kanade.tachiyomi.source.model

import kotlinx.serialization.json.JsonObject

class SMangaImpl : SManga {
    override var url: String = ""

    override var title: String = ""

    override var altTitles: List<String> = emptyList()

    @Suppress("PropertyName", "ktlint:standard:property-naming")
    override var thumbnail_url: String? = null

    override var banner: String? = null

    override var artist: String? = null

    override var author: String? = null

    override var status: Int = SManga.UNKNOWN

    override var language: String? = null

    override var originalLanguage: String? = null

    override var contentRating: SManga.ContentRating? = null

    override var rating: SManga.Rating? = null

    override var description: String? = null

    @Suppress("PropertyName", "ktlint:standard:property-naming")
    override var genre: String? = null

    override var genres: List<String> = emptyList()

    override var externalLinks: List<SManga.ExternalLink> = emptyList()

    override var extraInfo: List<SManga.ExtraInfo> = emptyList()

    override var trackers: Map<SManga.Tracker, String> = emptyMap()

    override var stats: SManga.Stats = SManga.Stats()

    override var readingMode: SManga.ReadingMode? = null

    @Suppress("PropertyName", "ktlint:standard:property-naming")
    override var update_strategy: UpdateStrategy = UpdateStrategy.ALWAYS_UPDATE

    override var memo: JsonObject = JsonObject(emptyMap())

    override var initialized: Boolean = false
}
