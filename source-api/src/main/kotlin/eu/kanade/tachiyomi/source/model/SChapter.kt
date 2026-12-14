@file:Suppress(
    "ComplexInterface",
    "DEPRECATION",
    "PropertyName",
    "SerialVersionUIDInSerializableClass",
    "ktlint:standard:property-naming",
) // Every chapter field and the Serializable shape are part of the extension API.

package eu.kanade.tachiyomi.source.model

import kotlinx.serialization.json.JsonObject
import java.io.Serializable
import kotlin.time.Instant

interface SChapter : Serializable {
    var url: String

    var name: String

    var thumbnail: Thumbnail?

    var volume: String?

    @Deprecated("Provide SChapter.number instead")
    var chapter_number: Float

    var number: String?

    @Deprecated("Provide SChapter.scanlators instead")
    var scanlator: String?

    var scanlators: List<String>

    var date_upload: Long

    var language: String?

    var contentAccess: ContentAccess

    var note: String?

    var stats: Stats

    var hasMusic: Boolean

    var memo: JsonObject

    fun copyFrom(other: SChapter) {
        name = other.name
        url = other.url
        date_upload = other.date_upload
        chapter_number = other.chapter_number
        scanlator = other.scanlator
        scanlators = other.scanlators
        thumbnail = other.thumbnail
        volume = other.volume
        number = other.number
        language = other.language
        contentAccess = other.contentAccess
        note = other.note
        stats = other.stats
        hasMusic = other.hasMusic
        memo = other.memo
    }

    fun copy(): SChapter =
        create().also { chapter ->
            chapter.copyFrom(this)
        }

    class Thumbnail(
        val url: String,
        val aspectRatio: Double = 1.0,
    ) : Serializable

    data class Stats(
        val views: Long? = null,
        val likes: Long? = null,
    ) : Serializable

    sealed interface ContentAccess : Serializable {
        data object Open : ContentAccess

        data object Unlocked : ContentAccess

        data object Locked : ContentAccess

        data class Scheduled(
            val unlockAt: Instant,
        ) : ContentAccess
    }

    companion object {
        fun create(): SChapter = SChapterImpl()
    }
}
