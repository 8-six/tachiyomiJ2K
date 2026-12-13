package eu.kanade.tachiyomi.ui.reader.novel

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import androidx.recyclerview.widget.RecyclerView
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.appbar.MaterialToolbar
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.data.database.models.ContentType
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.novel.NovelTextSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceManager
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/** Runs the real reader with a temporary database entry and a fixture-only source. */
class NovelReaderRestoreTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val db = Injekt.get<DatabaseHelper>()
    private val preferences = Injekt.get<PreferencesHelper>()
    private val source = RestoreSource()
    private lateinit var sources: MutableMap<Long, Source>
    private lateinit var manga: Manga
    private var activity: NovelReaderActivity? = null
    private var previousMode = 0
    private var previousVolume = false
    private var previousInverted = false
    private val chapters = mutableListOf<Chapter>()

    @Before
    @Suppress("UNCHECKED_CAST")
    fun seed() {
        previousMode = preferences.novelReadingMode().get()
        previousVolume = preferences.novelVolumeKeys().get()
        previousInverted = preferences.novelVolumeKeysInverted().get()
        preferences.novelReadingMode().set(NovelReaderViewModel.MODE_PAGED)
        preferences.novelVolumeKeys().set(true)
        preferences.novelVolumeKeysInverted().set(false)
        val manager = Injekt.get<SourceManager>()
        await { manager.get(0) != null }
        val field = SourceManager::class.java.getDeclaredField("sourcesMapFlow").apply { isAccessible = true }
        sources = (field.get(manager) as MutableStateFlow<MutableMap<Long, Source>>).value
        sources[source.id] = source
        manga =
            Manga.create(source.id).apply {
                title = "Novel reader restore fixture"
                url = "/novel-restore-${System.nanoTime()}"
                contentType = ContentType.NOVEL
                id = db.insertManga(this).executeAsBlocking().insertedId()
            }
        for (index in 1..3) {
            chapters +=
                Chapter.create().apply {
                    manga_id = manga.id
                    url = "${manga.url}/$index"
                    name = "Chapter $index"
                    chapter_number = index.toFloat()
                    source_order = 3 - index
                    read = index == 2
                    id = db.insertChapter(this).executeAsBlocking().insertedId()
                }
        }
    }

    @After
    fun cleanUp() {
        instrumentation.runOnMainSync { activity?.finish() }
        instrumentation.waitForIdleSync()
        runBlocking { NovelProgressWriter.drain() }
        if (::sources.isInitialized) sources.remove(source.id)
        if (chapters.isNotEmpty()) db.deleteChapters(chapters).executeAsBlocking()
        if (::manga.isInitialized) db.deleteManga(manga).executeAsBlocking()
        preferences.novelReadingMode().set(previousMode)
        preferences.novelVolumeKeys().set(previousVolume)
        preferences.novelVolumeKeysInverted().set(previousInverted)
    }

    @Test
    fun modeSwitchAfterPageTurnKeepsTheVisiblePage() {
        val reader = launch(0)
        await { position(reader)?.location != null && visiblePage(reader) != null }
        val first = position(reader)!!.offset
        advance(reader)
        await { visiblePage(reader)?.index?.let { it > 0 } == true }
        val turned = position(reader)!!.offset
        assertTrue(turned > first)
        preferences.novelReadingMode().set(NovelReaderViewModel.MODE_CHAPTER)
        await { position(reader)?.offset?.let { it >= turned } == true && visiblePage(reader) == null }
        assertEquals(chapters[0].id, position(reader)?.chapterId)
    }

    @Test
    fun readChapterRecreatesAtItsSessionOffsetAndFreshModelUsesSavedChapter() {
        val reader = launch(1)
        await { position(reader)?.location != null && visiblePage(reader) != null }
        advance(reader)
        await { visiblePage(reader)?.index?.let { it > 0 } == true }
        val saved = position(reader)!!
        val monitor = instrumentation.addMonitor(NovelReaderActivity::class.java.name, null, false)
        try {
            instrumentation.runOnMainSync { reader.recreate() }
            val recreated = instrumentation.waitForMonitorWithTimeout(monitor, 10_000) as NovelReaderActivity
            activity = recreated
            await { visiblePage(recreated)?.index?.let { it > 0 } == true }
            assertEquals(saved, position(recreated))
        } finally {
            instrumentation.removeMonitor(monitor)
        }

        // A fresh ViewModel simulates reading the saved bundle with no retained Activity state.
        val store = androidx.lifecycle.ViewModelStore()
        try {
            lateinit var model: NovelReaderViewModel
            instrumentation.runOnMainSync {
                model =
                    androidx.lifecycle.ViewModelProvider(
                        store,
                        androidx.lifecycle.ViewModelProvider.NewInstanceFactory(),
                    )[NovelReaderViewModel::class.java]
                model.init(manga.id!!, chapters[0].id!!, saved)
            }
            await {
                model.state.value.chapters
                    .singleOrNull()
                    ?.content != null
            }
            assertEquals(
                chapters[1].id,
                model.state.value.chapters
                    .single()
                    .id,
            )
            val document =
                model.state.value.chapters
                    .single()
                    .content!!
            assertEquals(
                saved.offset,
                model.state.value.restore!!
                    .resolve(document),
            )
        } finally {
            instrumentation.runOnMainSync { store.clear() }
        }
    }

    @Test
    fun closingTheReaderCancelsAnUnfinishedChapterLoad() {
        val reader = launch(2)
        runBlocking { withTimeout(10_000) { source.started.await() } }
        instrumentation.runOnMainSync { reader.finish() }
        runBlocking { withTimeout(10_000) { source.cancelled.await() } }
        runBlocking { NovelProgressWriter.drain() }
        val chapter = db.getChapter(chapters[2].id!!).executeAsBlocking()!!
        assertEquals(0, chapter.last_page_read)
        assertTrue(!chapter.read)
    }

    private fun launch(index: Int): NovelReaderActivity =
        (
            instrumentation.startActivitySync(
                NovelReaderActivity
                    .newIntent(instrumentation.targetContext, manga, chapters[index])
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            ) as NovelReaderActivity
        ).also { activity = it }

    private fun advance(reader: NovelReaderActivity) {
        instrumentation.runOnMainSync {
            reader.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_VOLUME_DOWN))
            reader.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_VOLUME_DOWN))
        }
    }

    private fun position(reader: NovelReaderActivity): NovelReaderViewModel.Restore? {
        val state = Bundle()
        instrumentation.runOnMainSync { instrumentation.callActivityOnSaveInstanceState(reader, state) }
        return state.getString("novel_position")?.let { Json.decodeFromString(it) }
    }

    private fun visiblePage(reader: NovelReaderActivity): NovelReaderItem.Page? {
        var page: NovelReaderItem.Page? = null
        instrumentation.runOnMainSync {
            val recycler = reader.findViewById<RecyclerView>(R.id.recycler)
            val adapter = recycler.adapter as? NovelReaderAdapter
            val toolbar = reader.findViewById<MaterialToolbar>(R.id.toolbar)
            if (toolbar.subtitle != null && recycler.layoutManager?.canScrollHorizontally() == true) {
                val center = recycler.findChildViewUnder(recycler.width / 2f, recycler.height / 2f)
                val index = center?.let(recycler::getChildAdapterPosition) ?: RecyclerView.NO_POSITION
                page = adapter?.currentList?.getOrNull(index) as? NovelReaderItem.Page
            }
        }
        return page
    }

    private fun await(condition: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + 10_000
        while (SystemClock.uptimeMillis() < deadline) {
            instrumentation.waitForIdleSync()
            if (condition()) return
            SystemClock.sleep(30)
        }
        assertTrue("The reader did not reach the expected state", condition())
    }

    private class RestoreSource :
        Source,
        NovelTextSource {
        override val id = -72L
        override val name = "Fixture"
        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()

        override suspend fun getMangaDetails(manga: SManga): SManga = manga

        override suspend fun getChapterList(manga: SManga): List<SChapter> = emptyList()

        override suspend fun getPageList(chapter: SChapter): List<Page> = emptyList()

        override suspend fun getChapterText(chapter: SChapter): String {
            if (chapter.url.endsWith("/3")) {
                started.complete(Unit)
                try {
                    awaitCancellation()
                } finally {
                    cancelled.complete(Unit)
                }
            }
            return (1..120).joinToString("") { index ->
                "<p>Paragraph $index. The reader saves a character offset when you switch modes.</p>"
            }
        }
    }
}
