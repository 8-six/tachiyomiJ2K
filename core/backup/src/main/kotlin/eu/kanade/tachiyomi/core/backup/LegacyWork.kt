@file:OptIn(ExperimentalSerializationApi::class)

// The numbers and names mirror the J2K backup wire format, which this module cannot change.
@file:Suppress("MagicNumber", "BooleanPropertyNaming")

package eu.kanade.tachiyomi.core.backup

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal data class LegacyWork(
    @ProtoNumber(1) val source: Long,
    @ProtoNumber(2) val url: String,
    @ProtoNumber(3) val title: String = "",
    @ProtoNumber(4) val artist: String? = null,
    @ProtoNumber(5) val author: String? = null,
    @ProtoNumber(6) val description: String? = null,
    @ProtoNumber(7) val genre: List<String> = emptyList(),
    @ProtoNumber(8) val status: Int = 0,
    @ProtoNumber(9) val thumbnailUrl: String? = null,
    @ProtoNumber(13) val dateAdded: Long = 0,
    @ProtoNumber(14) val viewer: Int = 0,
    @ProtoNumber(16) val chapters: List<LegacyChapter> = emptyList(),
    @ProtoNumber(17) val categories: List<Int> = emptyList(),
    @ProtoNumber(18) val tracking: List<LegacyTracking> = emptyList(),
    @ProtoNumber(100) val favorite: Boolean = true,
    @ProtoNumber(101) val chapterFlags: Int = 0,
    @ProtoNumber(102) val brokenHistory: List<LegacyBrokenHistory> = emptyList(),
    @ProtoNumber(103) val viewerFlags: Int? = null,
    @ProtoNumber(104) val history: List<LegacyHistory> = emptyList(),
    @ProtoNumber(105) val updateStrategy: Int = 0,
    @ProtoNumber(108) val excludedScanlators: List<String> = emptyList(),
    @ProtoNumber(112) val memo: String = "{}",
    @ProtoNumber(602) val customStatus: Int? = null,
    @ProtoNumber(800) val customTitle: String? = null,
    @ProtoNumber(801) val customArtist: String? = null,
    @ProtoNumber(802) val customAuthor: String? = null,
    @ProtoNumber(804) val customDescription: String? = null,
    @ProtoNumber(805) val customGenre: List<String>? = null,
    @ProtoNumber(810) val mergedMembers: List<LegacyMergedMember> = emptyList(),
    @ProtoNumber(811) val scanlatorPriority: List<String> = emptyList(),
    @ProtoNumber(812) val smartMergeMode: Int = 0,
    @ProtoNumber(813) val preferredTracker: Int = 0,
    @ProtoNumber(900) val contentType: Int = 0,
    @ProtoNumber(901) val contentTypeLocked: Boolean = false,
    @ProtoNumber(902) val highlights: List<LegacyHighlight> = emptyList(),
    // Tachi-only fields; J2K ignores unknown protobuf fields.
    @ProtoNumber(1000) val customCover: ByteArray? = null,
    @ProtoNumber(1001) val customGenresOverridden: Boolean? = null,
)
