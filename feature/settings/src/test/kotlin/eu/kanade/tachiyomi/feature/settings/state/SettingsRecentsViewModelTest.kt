package eu.kanade.tachiyomi.feature.settings.state

import android.content.Context
import android.os.Looper
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.GroupType
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class SettingsRecentsViewModelTest {
    private lateinit var preferences: Preferences
    private var clears = 0

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        val shared = context.getSharedPreferences("settings-recents-${System.nanoTime()}", Context.MODE_PRIVATE)

        preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
    }

    @Test
    fun `a fresh install has j2k's defaults`() {
        val state = viewModel().state.value

        assertEquals(SettingsRecentsState(), state.recents)
        assertTrue(state.modifiedKeys.isEmpty())
    }

    @Test
    fun `the rows use j2k's keys`() {
        assertEquals(preferences.collapseGroupedUpdates().key(), SettingsRecentsItems.collapseDay.key)
        assertEquals(preferences.showRecentsDownloads().key(), SettingsRecentsItems.downloadButton.key)
        assertEquals(preferences.sortFetchedTime().key(), SettingsRecentsItems.sortByFetch.key)
        assertEquals(preferences.groupChaptersHistory().key(), SettingsRecentsItems.historyGrouping.key)
        assertEquals(preferences.collapseGroupedHistory().key(), SettingsRecentsItems.collapseHistory.key)
    }

    @Test
    fun `events persist, mark the rows and restore puts the default back`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.DayCollapseChanged(isEnabled = true))
        viewModel.onEvent(SettingsEvent.RecentsDownloadButtonChanged(ShowRecentsDls.OnlyUnread))
        viewModel.onEvent(SettingsEvent.FetchSortChanged(isEnabled = true))
        viewModel.onEvent(SettingsEvent.HistoryGroupingChanged(GroupType.ByDay))
        viewModel.onEvent(SettingsEvent.HistoryCollapseChanged(isEnabled = false))

        assertTrue(preferences.collapseGroupedUpdates().get())
        assertEquals(ShowRecentsDls.OnlyUnread, preferences.showRecentsDownloads().get())
        assertTrue(preferences.sortFetchedTime().get())
        assertEquals(GroupType.ByDay, preferences.groupChaptersHistory().get())
        assertEquals(false, preferences.collapseGroupedHistory().get())
        assertEquals(
            SettingsRecentsItems.all.map(SettingsItem::key).toSet() - SettingsRecentsItems.actionKeys,
            viewModel.state.value.modifiedKeys,
        )

        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsRecentsItems.historyGrouping.key))

        assertEquals(GroupType.ByWeek, viewModel.state.value.recents.historyGrouping)
    }

    @Test
    fun `confirming clears the history once`() {
        viewModel().onEvent(SettingsEvent.HistoryClearConfirmed)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(1, clears)
    }

    private fun viewModel() =
        SettingsViewModel(
            preferences = preferences,
            shizuku = ShizukuInstallCheck { true },
            history = SettingsHistoryCleaner { clears++ },
        )
}
