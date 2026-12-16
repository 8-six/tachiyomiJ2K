@file:OptIn(ExperimentalSerializationApi::class)

// J2K wrote url/lastRead/readDuration in fields 0/1/2; LegacyBrokenFieldRemapper shifts them to these
// positive internal field numbers before ProtoBuf decoding because kotlinx ProtoBuf rejects field 0.
@file:Suppress("MagicNumber")

package eu.kanade.tachiyomi.core.backup

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal data class LegacyBrokenHistory(
    @ProtoNumber(1) val url: String,
    @ProtoNumber(2) val lastRead: Long,
    @ProtoNumber(3) val readDuration: Long = 0,
)
