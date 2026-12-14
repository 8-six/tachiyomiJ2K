@file:OptIn(ExperimentalSerializationApi::class)

// The numbers mirror the J2K brokenHistory wire format (field 0 for the chapter url).
@file:Suppress("MagicNumber")

package eu.kanade.tachiyomi.core.backup

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal data class LegacyBrokenHistory(
    @ProtoNumber(0) val url: String,
    @ProtoNumber(1) val lastRead: Long,
    @ProtoNumber(2) val readDuration: Long = 0,
)
