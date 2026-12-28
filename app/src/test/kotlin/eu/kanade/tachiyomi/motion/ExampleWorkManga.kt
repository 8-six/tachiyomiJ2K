package eu.kanade.tachiyomi.motion

import eu.kanade.tachiyomi.App
import eu.kanade.tachiyomi.source.model.SManga
import org.robolectric.RuntimeEnvironment
import java.io.File

internal fun ExampleWork.toManga(): SManga =
    SManga.create().also { manga ->
        manga.url = path
        manga.title = title
        manga.author = author
        manga.artist = author
        manga.description = description
        manga.genres = genres
        manga.status = SManga.ONGOING
        manga.thumbnail_url = coverAddress
        manga.initialized = true
    }

internal val ExampleWork.coverAddress: String
    get() = "file://${ExamplePictures.coverFile(folder = coverFolder(), number = number).absolutePath}"

internal fun coverFolder(): File = File((RuntimeEnvironment.getApplication() as App).filesDir, "example-covers")
