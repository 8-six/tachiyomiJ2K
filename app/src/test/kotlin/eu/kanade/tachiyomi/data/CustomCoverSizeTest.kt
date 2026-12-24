package eu.kanade.tachiyomi.data

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.WorkCustomCover
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.di.DatabaseBindings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class CustomCoverSizeTest {
    private val application = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `a custom cover of the allowed size can be read back`() =
        runTest {
            AndroidSqliteDriver(
                schema = TachiDatabase.Schema,
                context = application,
                name = "covers.db",
                windowSizeBytes = DatabaseBindings.CURSOR_WINDOW_BYTES,
            ).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), UnconfinedTestDispatcher(testScheduler))
                val key = WorkKey(sourceId = 1, path = "/a")
                val cover = ByteArray(WorkCustomCover.MAX_BYTES) { 1 }

                library.restore(
                    LibraryState(
                        categories = emptyList(),
                        works =
                            listOf(
                                WorkRecord(
                                    work = Work(key = key, title = "A", kind = MediaKind.MANGA, isFavorite = true),
                                    customInfo = WorkCustomInfo(cover = WorkCustomCover(cover)),
                                ),
                            ),
                    ),
                )

                assertEquals(
                    cover.size,
                    library
                        .fullSnapshot()
                        .works
                        .single()
                        .customInfo
                        ?.cover
                        ?.run { bytes.size },
                )
            }
        }
}
