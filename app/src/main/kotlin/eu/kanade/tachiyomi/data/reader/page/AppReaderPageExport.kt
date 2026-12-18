package eu.kanade.tachiyomi.data.reader.page

import android.app.Application
import android.os.Environment
import androidx.core.content.FileProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.feature.reader.manga.state.ExportedPage
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderPageExport
import kotlinx.coroutines.CoroutineDispatcher
import java.io.File

/**
 * The manga reader's page actions on the device: saved pages go through MediaStore to Pictures/<app>, or
 * Pictures/<app>/<work> with `create_folder_per_manga`, as J2K saves them; the shared page sits in the cache's
 * `shared_image` folder and leaves through the app's FileProvider.
 */
@Inject
@ContributesBinding(AppScope::class)
class AppReaderPageExport(
    application: Application,
    preferences: Preferences,
    @IoDispatcher ioDispatcher: CoroutineDispatcher,
) : ReaderPageExport {
    private val exporter =
        PageExporter(
            gallery = MediaStorePageGallery(application.contentResolver),
            picturesFolder = { workTitle ->
                PageFileNames.picturesFolder(
                    picturesDirectory = Environment.DIRECTORY_PICTURES,
                    appName = application.getString(R.string.app_name),
                    workTitle = workTitle,
                    isFolderPerWork = preferences.folderPerManga().get(),
                )
            },
            shareFolder = File(application.cacheDir, SHARE_FOLDER),
            uriOf = { file ->
                FileProvider.getUriForFile(application, "${application.packageName}.$PROVIDER_SUFFIX", file).toString()
            },
            ioDispatcher = ioDispatcher,
        )

    override suspend fun save(page: ExportedPage): Boolean = exporter.save(page)

    override suspend fun share(page: ExportedPage): String? = exporter.share(page)

    private companion object {
        const val SHARE_FOLDER = "shared_image"
        const val PROVIDER_SUFFIX = "files"
    }
}
