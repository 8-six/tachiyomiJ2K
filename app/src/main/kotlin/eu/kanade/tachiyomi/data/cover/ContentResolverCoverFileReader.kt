package eu.kanade.tachiyomi.data.cover

import android.app.Application
import androidx.core.net.toUri
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.feature.manga.state.CoverFile
import eu.kanade.tachiyomi.feature.manga.state.CoverFileReader
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException

@Inject
@ContributesBinding(AppScope::class)
class ContentResolverCoverFileReader(
    private val application: Application,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : CoverFileReader {
    override suspend fun read(uri: String): CoverFile =
        withContext(ioDispatcher) {
            try {
                application.contentResolver.openInputStream(uri.toUri())?.use(CoverFile::from) ?: CoverFile.Unreadable
            } catch (ignored: IOException) {
                CoverFile.Unreadable
            } catch (ignored: SecurityException) {
                CoverFile.Unreadable
            }
        }
}
