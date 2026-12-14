@file:OptIn(ExperimentalSerializationApi::class)

package eu.kanade.tachiyomi.core.backup

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal data class LegacyBackup(
    @ProtoNumber(1) val entries: List<LegacyWork> = emptyList(),
    @ProtoNumber(2) val categories: List<LegacyCategory> = emptyList(),
)
