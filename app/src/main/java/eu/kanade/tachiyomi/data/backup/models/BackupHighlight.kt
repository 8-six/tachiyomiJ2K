package eu.kanade.tachiyomi.data.backup.models

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// 8SIX -->

/** A novel highlight in a backup, identified by its chapter's url so it can be restored after the chapters. */
@Serializable
data class BackupHighlight(
    @ProtoNumber(1) var chapterUrl: String,
    @ProtoNumber(2) var start: Int,
    @ProtoNumber(3) var end: Int,
    @ProtoNumber(4) var text: String,
    @ProtoNumber(5) var color: Int = 0,
    @ProtoNumber(6) var note: String? = null,
    @ProtoNumber(7) var dateCreated: Long = 0,
)
// 8SIX <--
