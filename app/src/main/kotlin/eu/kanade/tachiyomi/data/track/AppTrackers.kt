package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.core.track.EnhancedSourceSettings
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.anilist.Anilist
import eu.kanade.tachiyomi.core.track.bangumi.Bangumi
import eu.kanade.tachiyomi.core.track.comick.ComicK
import eu.kanade.tachiyomi.core.track.hikka.Hikka
import eu.kanade.tachiyomi.core.track.kavita.Kavita
import eu.kanade.tachiyomi.core.track.kitsu.Kitsu
import eu.kanade.tachiyomi.core.track.komga.Komga
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBaka
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions
import eu.kanade.tachiyomi.core.track.mangaupdates.MangaUpdates
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeList
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
import eu.kanade.tachiyomi.core.track.shikimori.Shikimori
import eu.kanade.tachiyomi.core.track.suwayomi.Suwayomi
import okhttp3.OkHttpClient

/**
 * The app's trackers in J2K's settings order, the enhanced ones last. The OAuth client secrets come from the build's
 * environment and are empty in a build without them, where those trackers say they can't log in.
 *
 * [localClient] reaches self-hosted servers on the local network, so it skips DNS over HTTPS (D-154).
 */
internal object AppTrackers {
    /** What the user chose about the details trackers provide, read each time a tracker builds them. */
    data class Options(
        val metadata: () -> MetadataOptions = { MetadataOptions() },
        val mangaBaka: () -> MangaBakaMetadataOptions = { MangaBakaMetadataOptions() },
    )

    fun create(
        credentials: TrackCredentials,
        client: OkHttpClient,
        localClient: OkHttpClient,
        sourceSettings: EnhancedSourceSettings,
        options: Options = Options(),
    ): List<TrackService> {
        val version = BuildConfig.VERSION_NAME
        val applicationId = BuildConfig.APPLICATION_ID

        return listOf(
            MyAnimeList(credentials = credentials, client = client, metadataOptions = options.metadata),
            Anilist(credentials = credentials, client = client, metadataOptions = options.metadata),
            Kitsu(
                credentials = credentials,
                client = client,
                oauthClient = oauth(id = BuildConfig.KITSU_CLIENT_ID, secret = BuildConfig.KITSU_CLIENT_SECRET),
                metadataOptions = options.metadata,
            ),
            MangaUpdates(credentials = credentials, client = client),
            Shikimori(
                credentials = credentials,
                client = client,
                oauthClient = oauth(id = BuildConfig.SHIKIMORI_CLIENT_ID, secret = BuildConfig.SHIKIMORI_CLIENT_SECRET),
            ),
            Bangumi(
                credentials = credentials,
                client = client,
                oauthClient = oauth(id = BuildConfig.BANGUMI_CLIENT_ID, secret = BuildConfig.BANGUMI_CLIENT_SECRET),
                userAgent = Bangumi.userAgent(versionName = version, applicationId = applicationId),
                metadataOptions = options.metadata,
            ),
            Hikka(
                credentials = credentials,
                client = client,
                oauthClient = oauth(id = BuildConfig.HIKKA_CLIENT_ID, secret = BuildConfig.HIKKA_CLIENT_SECRET),
            ),
            MangaBaka(
                credentials = credentials,
                client = client,
                userAgent = MangaBaka.userAgent(versionName = version, applicationId = applicationId),
                metadataOptions = options.mangaBaka,
            ),
            ComicK(
                credentials = credentials,
                client = client,
                userAgent =
                    ComicK.userAgent(
                        versionName = version,
                        applicationId = applicationId,
                        commitSha = BuildConfig.COMMIT_SHA,
                    ),
                metadataOptions = options.metadata,
            ),
        ) + enhanced(credentials = credentials, localClient = localClient, sourceSettings = sourceSettings)
    }

    private fun enhanced(
        credentials: TrackCredentials,
        localClient: OkHttpClient,
        sourceSettings: EnhancedSourceSettings,
    ): List<TrackService> =
        listOf(
            Komga(credentials = credentials, client = localClient),
            Kavita(
                credentials = credentials,
                client = localClient,
                userAgent = Kavita.userAgent(BuildConfig.VERSION_NAME),
                sourceSettings = sourceSettings,
            ),
            Suwayomi(credentials = credentials, client = localClient, sourceSettings = sourceSettings),
        )

    private fun oauth(
        id: String,
        secret: String,
    ): OAuthClient = OAuthClient(clientId = id, clientSecret = secret)
}
