@file:OptIn(ExperimentalSerializationApi::class)

// The numbers and types mirror the J2K backup wire format, which this module cannot change.
@file:Suppress("MagicNumber")

package eu.kanade.tachiyomi.core.backup

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal data class LegacyCategory(
    @ProtoNumber(1) val name: String,
    @ProtoNumber(2) val order: Int = 0,
    // Mihon's number for it. J2K writes none.
    @ProtoNumber(3) val id: Long = 0,
    @ProtoNumber(100) val flags: Int = 0,
    @ProtoNumber(800) val mangaSort: Char? = null,
    @ProtoNumber(803) val parentName: String? = null,
    @ProtoNumber(804) val trackerStatus: Int = 0,
    @ProtoNumber(805) val updateInterval: Int = 0,
    @ProtoNumber(806) val dateAdded: Long = 0,
    @ProtoNumber(807) val dateModified: Long = 0,
    @ProtoNumber(808) val contentType: Int = 0,
)
