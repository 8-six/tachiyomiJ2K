package eu.kanade.tachiyomi.data.track

import android.content.Context
import eu.kanade.tachiyomi.data.track.anilist.Anilist
import eu.kanade.tachiyomi.data.track.bangumi.Bangumi
import eu.kanade.tachiyomi.data.track.comick.ComicK
import eu.kanade.tachiyomi.data.track.hikka.Hikka
import eu.kanade.tachiyomi.data.track.kavita.Kavita
import eu.kanade.tachiyomi.data.track.kitsu.Kitsu
import eu.kanade.tachiyomi.data.track.komga.Komga
import eu.kanade.tachiyomi.data.track.mangabaka.MangaBaka
import eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates
import eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeList
import eu.kanade.tachiyomi.data.track.shikimori.Shikimori
import eu.kanade.tachiyomi.data.track.suwayomi.Suwayomi
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

class TrackManager(
    context: Context,
) {
    companion object {
        const val MYANIMELIST = 1
        const val ANILIST = 2
        const val KITSU = 3
        const val SHIKIMORI = 4
        const val BANGUMI = 5
        const val KOMGA = 6
        const val MANGA_UPDATES = 7
        const val KAVITA = 8
        const val SUWAYOMI = 9
        const val HIKKA = 10
        const val MANGABAKA = 11
        const val COMICK = 12
    }

    val myAnimeList = MyAnimeList(context, MYANIMELIST)
    val aniList = Anilist(context, ANILIST)
    val kitsu = Kitsu(context, KITSU)
    val shikimori = Shikimori(context, SHIKIMORI)
    val bangumi = Bangumi(context, BANGUMI)
    val komga = Komga(context, KOMGA)
    val mangaUpdates = MangaUpdates(context, MANGA_UPDATES)
    val kavita = Kavita(context, KAVITA)
    val suwayomi = Suwayomi(context, SUWAYOMI)
    val hikka = Hikka(context, HIKKA)
    val mangaBaka = MangaBaka(context, MANGABAKA)
    val comicK = ComicK(context, COMICK)

    val services =
        listOf(
            myAnimeList,
            aniList,
            kitsu,
            shikimori,
            bangumi,
            komga,
            mangaUpdates,
            kavita,
            suwayomi,
            hikka,
            mangaBaka,
            comicK,
        )

    /** The order trackers are asked for details in when the user has no preference: the ones with the most data first. */
    val metadataPriority =
        listOf(
            mangaBaka,
            comicK,
            aniList,
            mangaUpdates,
            myAnimeList,
            kitsu,
            shikimori,
            bangumi,
            hikka,
        )

    fun getService(id: Int) = services.find { it.id == id }

    // 8SIX -->

    /** The trackers asked for details in the order the user set, each with whether it's used. */
    fun metadataTrackers(): List<Pair<TrackService, Boolean>> =
        Injekt
            .get<TrackPreferences>()
            .metadataTrackerItems(metadataPriority.map { it.id })
            .mapNotNull { item ->
                item.key
                    .toIntOrNull()
                    ?.let(::getService)
                    ?.let { it to item.enabled }
            }

    /** [metadataPriority] in the order the user set. */
    fun metadataOrder(): List<TrackService> = metadataTrackers().map { it.first }
    // 8SIX <--

    fun hasLoggedServices() = services.any { it.isLogged }
}
