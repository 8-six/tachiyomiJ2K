@file:Suppress("MagicNumber") // Tracker status integers are fixed by each tracker service API.

package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.domain.library.TrackingStatus

internal object TrackingStatusMapper {
    private const val MYANIMELIST = 1
    private const val ANILIST = 2
    private const val KITSU = 3
    private const val SHIKIMORI = 4
    private const val BANGUMI = 5
    private const val KOMGA = 6
    private const val MANGA_UPDATES = 7
    private const val KAVITA = 8
    private const val SUWAYOMI = 9
    private const val HIKKA = 10
    private const val MANGABAKA = 11
    private const val COMICK = 12

    private val reading = TrackingStatus.READING
    private val rereading = TrackingStatus.REREADING
    private val planned = TrackingStatus.PLANNED
    private val onHold = TrackingStatus.ON_HOLD
    private val completed = TrackingStatus.COMPLETED
    private val dropped = TrackingStatus.DROPPED

    private val statuses: Map<Int, Map<Int, TrackingStatus>> =
        mapOf(
            MYANIMELIST to
                mapOf(
                    1 to reading,
                    2 to completed,
                    3 to onHold,
                    4 to dropped,
                    6 to planned,
                    7 to rereading,
                ),
            ANILIST to
                mapOf(
                    1 to reading,
                    2 to completed,
                    3 to onHold,
                    4 to dropped,
                    5 to planned,
                    6 to rereading,
                ),
            KITSU to mapOf(1 to reading, 2 to completed, 3 to onHold, 4 to dropped, 5 to planned),
            SHIKIMORI to
                mapOf(
                    1 to reading,
                    2 to completed,
                    3 to onHold,
                    4 to dropped,
                    5 to planned,
                    6 to rereading,
                ),
            BANGUMI to mapOf(1 to planned, 2 to completed, 3 to reading, 4 to onHold, 5 to dropped),
            KOMGA to mapOf(1 to planned, 2 to reading, 3 to completed),
            KAVITA to mapOf(1 to planned, 2 to reading, 3 to completed),
            SUWAYOMI to mapOf(1 to planned, 2 to reading, 3 to completed),
            MANGA_UPDATES to mapOf(0 to reading, 1 to planned, 2 to completed, 3 to dropped, 4 to onHold),
            HIKKA to
                mapOf(
                    0 to reading,
                    1 to completed,
                    2 to onHold,
                    3 to dropped,
                    4 to planned,
                    5 to rereading,
                ),
            MANGABAKA to
                mapOf(
                    1 to reading,
                    2 to completed,
                    3 to onHold,
                    4 to dropped,
                    5 to planned,
                    6 to rereading,
                    7 to planned,
                ),
            COMICK to
                mapOf(
                    1 to reading,
                    2 to completed,
                    3 to onHold,
                    4 to planned,
                    5 to dropped,
                ),
        )

    fun map(
        syncId: Int,
        status: Int,
    ): TrackingStatus? = statuses[syncId]?.get(status)
}
