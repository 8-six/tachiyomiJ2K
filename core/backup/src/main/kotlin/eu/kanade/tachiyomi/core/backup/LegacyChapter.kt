@file:OptIn(ExperimentalSerializationApi::class)

// The numbers and names mirror the J2K backup wire format, which this module cannot change.
@file:Suppress("MagicNumber", "BooleanPropertyNaming")

package eu.kanade.tachiyomi.core.backup

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal data class LegacyChapter(
    @ProtoNumber(1) val url: String,
    @ProtoNumber(2) val name: String,
    @ProtoNumber(4) val read: Boolean = false,
    @ProtoNumber(5) val bookmarked: Boolean = false,
    @ProtoNumber(6) val position: Long = 0,
    @ProtoNumber(10) val sourceOrder: Long = 0,
)
