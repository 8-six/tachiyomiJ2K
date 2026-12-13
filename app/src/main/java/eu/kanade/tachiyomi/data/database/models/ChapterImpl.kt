package eu.kanade.tachiyomi.data.database.models

import kotlinx.serialization.json.JsonObject

class ChapterImpl : Chapter {
    override var id: Long? = null

    @Suppress("ktlint:standard:property-naming")
    override var manga_id: Long? = null

    override lateinit var url: String

    override lateinit var name: String

    override var scanlator: String? = null

    override var read: Boolean = false

    override var bookmark: Boolean = false

    @Suppress("ktlint:standard:property-naming")
    override var bookmark_color: Int = 0

    override var blacklisted: Boolean = false

    @Suppress("ktlint:standard:property-naming")
    override var last_page_read: Int = 0

    @Suppress("ktlint:standard:property-naming")
    override var pages_left: Int = 0

    @Suppress("ktlint:standard:property-naming")
    override var date_fetch: Long = 0

    @Suppress("ktlint:standard:property-naming")
    override var date_upload: Long = 0

    @Suppress("ktlint:standard:property-naming")
    override var chapter_number: Float = 0f

    @Suppress("ktlint:standard:property-naming")
    override var source_order: Int = 0

    override var memo: JsonObject = JsonObject(emptyMap())

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false

        val chapter = other as Chapter
        return url == chapter.url
    }

    override fun hashCode(): Int = url.hashCode()
}
