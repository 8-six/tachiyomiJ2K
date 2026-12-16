@file:OptIn(ExperimentalSerializationApi::class)

// The numbers and names mirror the J2K backup wire format, which this module cannot change.
@file:Suppress("MagicNumber")

package eu.kanade.tachiyomi.core.backup

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal data class LegacyHighlight(
    @ProtoNumber(1) val chapterUrl: String,
    @ProtoNumber(2) val start: Int,
    @ProtoNumber(3) val end: Int,
    @ProtoNumber(4) val text: String,
    @ProtoNumber(5) val color: Int = 0,
    @ProtoNumber(6) val note: String? = null,
    @ProtoNumber(7) val dateCreated: Long = 0,
)
