@file:Suppress("OVERRIDE_DEPRECATION") // Deprecated API members stay for binary compatibility with extensions.

package eu.kanade.tachiyomi.source.model

import kotlinx.serialization.json.JsonObject

class SChapterImpl : SChapter {
    override var url: String = ""

    override var name: String = ""

    override var thumbnail: SChapter.Thumbnail? = null

    override var volume: String? = null

    @Suppress("PropertyName", "ktlint:standard:property-naming")
    override var chapter_number: Float = -1f

    override var number: String? = null

    override var scanlator: String? = null

    override var scanlators: List<String> = emptyList()

    @Suppress("PropertyName", "ktlint:standard:property-naming")
    override var date_upload: Long = 0

    override var language: String? = null

    override var contentAccess: SChapter.ContentAccess = SChapter.ContentAccess.Open

    override var note: String? = null

    override var stats: SChapter.Stats = SChapter.Stats()

    override var hasMusic: Boolean = false

    override var memo: JsonObject = JsonObject(emptyMap())
}
