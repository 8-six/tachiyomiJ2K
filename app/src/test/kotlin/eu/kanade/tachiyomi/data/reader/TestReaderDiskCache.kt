package eu.kanade.tachiyomi.data.reader

import android.app.Application
import java.io.File

internal fun testReaderDiskCache(
    application: Application,
    isIncognito: Boolean = false,
): ReaderDiskCache =
    ReaderDiskCache(
        folder = File(application.cacheDir, "chapter_disk_cache"),
        pagesAhead = { 4 },
        isIncognito = { isIncognito },
    )
