@file:OptIn(ExperimentalSerializationApi::class)

// The numbers and names mirror the J2K backup wire format, which this module cannot change.
@file:Suppress("MagicNumber", "BooleanPropertyNaming")

package eu.kanade.tachiyomi.core.backup

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal data class LegacyMergedMember(
    @ProtoNumber(1) val source: Long,
    @ProtoNumber(2) val url: String,
    @ProtoNumber(3) val title: String = "",
    @ProtoNumber(4) val thumbnailUrl: String? = null,
    @ProtoNumber(5) val priority: Int = 0,
    @ProtoNumber(6) val isInfoManga: Boolean = false,
    @ProtoNumber(7) val getChapterUpdates: Boolean = true,
)
