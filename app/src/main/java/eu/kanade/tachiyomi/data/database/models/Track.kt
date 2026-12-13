package eu.kanade.tachiyomi.data.database.models

import java.io.Serializable

interface Track : Serializable {
    var id: Long?

    @Suppress("ktlint:standard:property-naming")
    var manga_id: Long

    @Suppress("ktlint:standard:property-naming")
    var sync_id: Int

    @Suppress("ktlint:standard:property-naming")
    var media_id: Long

    @Suppress("ktlint:standard:property-naming")
    var library_id: Long?

    var title: String

    @Suppress("ktlint:standard:property-naming")
    var last_chapter_read: Float

    @Suppress("ktlint:standard:property-naming")
    var total_chapters: Int

    var score: Float

    var status: Int

    @Suppress("ktlint:standard:property-naming")
    var started_reading_date: Long

    @Suppress("ktlint:standard:property-naming")
    var finished_reading_date: Long

    @Suppress("ktlint:standard:property-naming")
    var tracking_url: String

    var private: Boolean

    fun copyPersonalFrom(other: Track) {
        last_chapter_read = other.last_chapter_read
        score = other.score
        status = other.status
        started_reading_date = other.started_reading_date
        finished_reading_date = other.finished_reading_date
        private = other.private
    }

    companion object {
        fun create(serviceId: Int): Track =
            TrackImpl().apply {
                sync_id = serviceId
            }
    }
}
