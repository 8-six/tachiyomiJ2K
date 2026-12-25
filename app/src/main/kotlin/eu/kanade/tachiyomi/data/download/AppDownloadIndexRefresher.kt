package eu.kanade.tachiyomi.data.download

import android.util.Log
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.settings.state.DownloadIndexRefresher
import eu.kanade.tachiyomi.source.local.LocalSource
import java.io.IOException

/** Reads the downloads of every stored work from the download folder again. */
@Inject
@ContributesBinding(AppScope::class)
class AppDownloadIndexRefresher(
    private val library: LibraryRepository,
    private val sources: SourceRegistry,
    private val manager: DownloadManager,
) : DownloadIndexRefresher {
    override suspend fun refresh(): Int? = refresh(isOtherFolder = false)

    /** [refresh] for a folder that may be another one than the known downloads were in. */
    suspend fun refresh(isOtherFolder: Boolean): Int? {
        // The library's own work comes last, so it gets the folder that another work of the same title shares.
        val entries = library.snapshot().sortedBy { entry -> entry.work.isFavorite }
        val works =
            entries.mapNotNull { entry ->
                val key = entry.work.key
                val sourceName =
                    downloadSourceName(registry = sources, sourceId = key.sourceId)
                        .takeUnless { key.sourceId == LocalSource.ID }

                sourceName?.let { name ->
                    DownloadWork(
                        source = DownloadSource(id = key.sourceId, name = name),
                        path = key.path,
                        title = entry.work.title,
                    )
                }
            }

        return try {
            manager.refreshIndex(works = works, isOtherFolder = isOtherFolder)
        } catch (error: IOException) {
            Log.w("TachiDownload", "Cannot read the download folder", error)

            null
        }
    }
}
