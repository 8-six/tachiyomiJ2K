@file:OptIn(ExperimentalSerializationApi::class)

// The numbers and names mirror the J2K backup wire format, which this module cannot change.
@file:Suppress("MagicNumber", "BooleanPropertyNaming")

package eu.kanade.tachiyomi.core.backup

import eu.kanade.tachiyomi.domain.chapter.ChapterNumberRecognition
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal data class LegacyChapter(
    @ProtoNumber(1) val url: String,
    @ProtoNumber(2) val name: String,
    @ProtoNumber(3) val scanlator: String? = null,
    @ProtoNumber(4) val read: Boolean = false,
    @ProtoNumber(5) val bookmarked: Boolean = false,
    @ProtoNumber(6) val position: Long = 0,
    @ProtoNumber(7) val dateFetch: Long = 0,
    @ProtoNumber(8) val dateUpload: Long = 0,
    @ProtoNumber(9) val chapterNumber: Float = 0f,
    @ProtoNumber(10) val sourceOrder: Long = 0,
    @ProtoNumber(13) val memo: String = "{}",
    @ProtoNumber(800) val pagesLeft: Int = 0,
    @ProtoNumber(801) val bookmarkColor: Int = 0,
    @ProtoNumber(802) val blacklisted: Boolean = false,
)

/** J2K's word for a chapter it could not number. Zero is a number, but it is also what older backups say for none. */
internal const val NO_CHAPTER_NUMBER = -1f

internal fun LegacyChapter.numberIn(workTitle: String): Double? =
    when {
        !chapterNumber.isFinite() || chapterNumber == NO_CHAPTER_NUMBER -> null
        chapterNumber == 0f -> ChapterNumberRecognition.recognize(chapterName = name, workTitle = workTitle)
        else -> chapterNumber.toDouble()
    }
