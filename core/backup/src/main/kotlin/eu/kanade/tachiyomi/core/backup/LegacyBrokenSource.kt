@file:OptIn(ExperimentalSerializationApi::class)

// J2K wrote name in field 0 and sourceId in field 1; LegacyBrokenFieldRemapper rewrites those to these
// positive internal field numbers before ProtoBuf decoding because kotlinx ProtoBuf rejects field 0.
@file:Suppress("MagicNumber")

package eu.kanade.tachiyomi.core.backup

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal data class LegacyBrokenSource(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val sourceId: Long,
)
