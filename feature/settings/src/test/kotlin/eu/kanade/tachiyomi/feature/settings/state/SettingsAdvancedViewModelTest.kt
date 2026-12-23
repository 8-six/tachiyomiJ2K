package eu.kanade.tachiyomi.feature.settings.state

import android.content.Context
import android.os.Looper
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

private const val LOG_URI = "content://eu.kanade.tachiyomi.files/logs/tachiyomi_crash_logs.txt"

@RunWith(RobolectricTestRunner::class)
class SettingsAdvancedViewModelTest {
    private var clears = 0
    private var isClearOk = true
    private val shared =
        RuntimeEnvironment
            .getApplication()
            .getSharedPreferences("advanced-vm-${System.nanoTime()}", Context.MODE_PRIVATE)
    private val preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
    private val cache = FakeChapterCacheStore()
    private val refreshes = mutableListOf<LibraryRefreshTarget>()
    private var dumps = 0
    private val dumpedLog = CompletableDeferred<String?>()
    private val cleanupCalls = mutableListOf<Pair<Boolean, Boolean>>()
    private var cleanupGate: CompletableDeferred<Int>? = null
    private var cleanupResult = 0
    private var indexRefreshes = 0
    private val foundDownloads = CompletableDeferred<Int?>()
    private val viewModel =
        SettingsAdvancedViewModel(
            preferences = preferences,
            webViewData =
                WebViewDataCleaner {
                    clears += 1
                    isClearOk
                },
            chapterCache = cache,
            libraryRefresh =
                LibraryRefreshStarter { target ->
                    refreshes += target
                    true
                },
            crashLogs =
                CrashLogDumper {
                    dumps += 1
                    dumpedLog.await()
                },
            dataCleaner =
                object : AdvancedDataCleaner {
                    override suspend fun clearCookies() = Unit

                    override suspend fun clearCoverCache() = Unit
                },
            downloadedChapters =
                DownloadedChaptersCleaner { removeRead, removeNonFavorite ->
                    cleanupCalls += removeRead to removeNonFavorite
                    cleanupGate?.await() ?: cleanupResult
                },
            downloadIndex =
                DownloadIndexRefresher {
                    indexRefreshes += 1
                    foundDownloads.await()
                },
        )

    @Test
    fun `dump crash logs writes the file once and shares it once`() {
        viewModel.onEvent(SettingsAdvancedEvent.DumpLogsRequested)

        assertTrue(viewModel.state.value.isDumpingLogs)

        viewModel.onEvent(SettingsAdvancedEvent.DumpLogsRequested)
        dumpedLog.complete(LOG_URI)
        idle()

        assertEquals(1, dumps)
        assertFalse(viewModel.state.value.isDumpingLogs)
        assertEquals(LOG_URI, viewModel.state.value.sharedLog)
        assertNull(viewModel.state.value.notice)

        viewModel.onEvent(SettingsAdvancedEvent.LogShared)

        assertNull(viewModel.state.value.sharedLog)
    }

    @Test
    fun `a log that cannot be written says so and shares nothing`() {
        dumpedLog.complete(null)

        viewModel.onEvent(SettingsAdvancedEvent.DumpLogsRequested)
        idle()

        assertNull(viewModel.state.value.sharedLog)
        assertEquals(SettingsAdvancedNotice.LOGS_FAILED, viewModel.state.value.notice)
    }

    @Test
    fun `opening debug info is left to navigation`() {
        val before = viewModel.state.value

        viewModel.onEvent(SettingsAdvancedEvent.DebugInfoOpened)

        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun `the cache size is measured on open and again after a clear`() {
        idle()

        assertEquals(CACHE_BYTES, viewModel.state.value.chapterCacheBytes)

        viewModel.onEvent(SettingsAdvancedEvent.ClearChapterCacheRequested)
        idle()

        assertEquals(1, cache.clears)
        assertEquals(0L, viewModel.state.value.chapterCacheBytes)
        assertEquals(2, viewModel.state.value.clearedCacheFiles)
        assertFalse(viewModel.state.value.isClearingChapterCache)

        viewModel.onEvent(SettingsAdvancedEvent.ChapterCacheResultShown)

        assertNull(viewModel.state.value.clearedCacheFiles)
    }

    @Test
    fun `a cache that cannot be cleared reports the failure`() {
        cache.isFailing = true

        viewModel.onEvent(SettingsAdvancedEvent.ClearChapterCacheRequested)
        idle()

        assertEquals(CHAPTER_CACHE_CLEAR_FAILED, viewModel.state.value.clearedCacheFiles)
        assertEquals(CACHE_BYTES, viewModel.state.value.chapterCacheBytes)
    }

    @Test
    fun `the refresh rows start the library update with their target`() {
        viewModel.onEvent(SettingsAdvancedEvent.LibraryRefreshRequested(LibraryRefreshTarget.COVERS))
        viewModel.onEvent(SettingsAdvancedEvent.LibraryRefreshRequested(LibraryRefreshTarget.METADATA))

        assertEquals(listOf(LibraryRefreshTarget.COVERS, LibraryRefreshTarget.METADATA), refreshes)
    }

    @Test
    fun `the row asks first and cancel clears nothing`() {
        viewModel.onEvent(SettingsAdvancedEvent.ClearWebViewRequested)

        assertTrue(viewModel.state.value.isClearWebViewConfirmVisible)

        viewModel.onEvent(SettingsAdvancedEvent.ClearWebViewDismissed)
        idle()

        assertFalse(viewModel.state.value.isClearWebViewConfirmVisible)
        assertEquals(0, clears)
    }

    @Test
    fun `confirming clears the WebView data once and reports it`() {
        viewModel.onEvent(SettingsAdvancedEvent.ClearWebViewRequested)
        viewModel.onEvent(SettingsAdvancedEvent.ClearWebViewConfirmed)
        idle()

        assertEquals(1, clears)
        assertFalse(viewModel.state.value.isClearWebViewConfirmVisible)
        assertEquals(true, viewModel.state.value.isWebViewCleared)

        viewModel.onEvent(SettingsAdvancedEvent.ResultShown)

        assertNull(viewModel.state.value.isWebViewCleared)
    }

    @Test
    fun `a failure is reported`() {
        isClearOk = false

        viewModel.onEvent(SettingsAdvancedEvent.ClearWebViewConfirmed)
        idle()

        assertEquals(false, viewModel.state.value.isWebViewCleared)
        assertFalse(viewModel.state.value.isClearingWebView)
    }

    @Test
    fun `the network rows start from J2K's defaults`() {
        val state = viewModel.state.value

        assertEquals(SETTINGS_DOH_DISABLED, state.dohProvider)
        assertEquals(PreferenceDefaults.DEFAULT_USER_AGENT, state.userAgent)
        assertFalse(state.isUserAgentModified)
    }

    @Test
    fun `a DoH provider is stored under J2K's key and asks for a restart`() {
        viewModel.onEvent(SettingsAdvancedEvent.DohProviderChanged(4))

        assertEquals(4, shared.getInt("doh_provider", 0))
        assertEquals(4, viewModel.state.value.dohProvider)
        assertEquals(SettingsAdvancedNotice.RESTART_REQUIRED, viewModel.state.value.notice)

        viewModel.onEvent(SettingsAdvancedEvent.NoticeShown)
        viewModel.onEvent(SettingsAdvancedEvent.DohProviderChanged(4))

        assertNull(viewModel.state.value.notice)

        viewModel.onEvent(SettingsAdvancedEvent.DohProviderRestored)

        assertFalse(shared.contains("doh_provider"))
        assertEquals(SETTINGS_DOH_DISABLED, viewModel.state.value.dohProvider)
    }

    @Test
    fun `a user agent is trimmed, stored and restored`() {
        viewModel.onEvent(SettingsAdvancedEvent.UserAgentChanged("  Tachi/1.0  "))

        assertEquals("Tachi/1.0", shared.getString("default_user_agent", null))
        assertTrue(viewModel.state.value.isUserAgentModified)

        viewModel.onEvent(SettingsAdvancedEvent.UserAgentRestored)

        assertFalse(shared.contains("default_user_agent"))
        assertEquals(PreferenceDefaults.DEFAULT_USER_AGENT, viewModel.state.value.userAgent)
        assertFalse(viewModel.state.value.isUserAgentModified)
    }

    @Test
    fun `a blank user agent restores the default`() {
        viewModel.onEvent(SettingsAdvancedEvent.UserAgentChanged("Tachi/1.0"))
        viewModel.onEvent(SettingsAdvancedEvent.UserAgentChanged("   "))

        assertFalse(shared.contains("default_user_agent"))
    }

    @Test
    fun `an invalid user agent keeps the old value and says so`() {
        viewModel.onEvent(SettingsAdvancedEvent.UserAgentChanged("Tachi/1.0"))
        viewModel.onEvent(SettingsAdvancedEvent.UserAgentChanged("Tachi\nAgent"))
        viewModel.onEvent(SettingsAdvancedEvent.UserAgentChanged("Tachié"))

        assertEquals("Tachi/1.0", shared.getString("default_user_agent", null))
        assertEquals(SettingsAdvancedNotice.USER_AGENT_INVALID, viewModel.state.value.notice)
    }

    @Test
    fun `a change made elsewhere reaches the page`() {
        preferences.dohProvider().set(1)
        idle()

        assertEquals(1, viewModel.state.value.dohProvider)
    }

    @Test
    fun `clean downloaded chapters passes the dialog choices and reports the count once`() {
        cleanupResult = 3

        viewModel.onEvent(
            SettingsAdvancedEvent.CleanDownloadedChaptersRequested(
                isDeletingRead = true,
                isDeletingNonFavorite = false,
            ),
        )
        idle()

        assertEquals(listOf(true to false), cleanupCalls)
        assertEquals(3, viewModel.state.value.cleanedDownloadFolders)
        assertFalse(viewModel.state.value.isCleaningDownloads)

        viewModel.onEvent(SettingsAdvancedEvent.DownloadCleanupResultShown)

        assertNull(viewModel.state.value.cleanedDownloadFolders)
    }

    @Test
    fun `refreshing the downloads runs once and reports what it found once`() {
        viewModel.onEvent(SettingsAdvancedEvent.RefreshDownloadsRequested)
        viewModel.onEvent(SettingsAdvancedEvent.RefreshDownloadsRequested)

        assertTrue(viewModel.state.value.isFindingDownloads)
        assertEquals(SettingsAdvancedNotice.FINDING_DOWNLOADS, viewModel.state.value.notice)

        foundDownloads.complete(12)
        idle()

        assertEquals(1, indexRefreshes)
        assertEquals(12, viewModel.state.value.foundDownloads)
        assertFalse(viewModel.state.value.isFindingDownloads)

        viewModel.onEvent(SettingsAdvancedEvent.DownloadsFoundShown)

        assertNull(viewModel.state.value.foundDownloads)
    }

    @Test
    fun `a download folder that cannot be read says so`() {
        viewModel.onEvent(SettingsAdvancedEvent.RefreshDownloadsRequested)
        viewModel.onEvent(SettingsAdvancedEvent.NoticeShown)
        foundDownloads.complete(null)
        idle()

        assertEquals(SettingsAdvancedNotice.DOWNLOADS_UNREADABLE, viewModel.state.value.notice)
        assertNull(viewModel.state.value.foundDownloads)
    }

    @Test
    fun `a cleanup already running ignores another request`() {
        val gate = CompletableDeferred<Int>()

        cleanupGate = gate
        viewModel.onEvent(
            SettingsAdvancedEvent.CleanDownloadedChaptersRequested(
                isDeletingRead = true,
                isDeletingNonFavorite = true,
            ),
        )
        assertTrue(viewModel.state.value.isCleaningDownloads)
        viewModel.onEvent(
            SettingsAdvancedEvent.CleanDownloadedChaptersRequested(
                isDeletingRead = false,
                isDeletingNonFavorite = false,
            ),
        )
        gate.complete(2)
        idle()

        assertEquals(listOf(true to true), cleanupCalls)
        assertEquals(2, viewModel.state.value.cleanedDownloadFolders)
        assertFalse(viewModel.state.value.isCleaningDownloads)
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
    }
}
