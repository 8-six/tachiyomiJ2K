package eu.kanade.tachiyomi.feature.settings.state

import android.content.Context
import android.os.Looper
import eu.kanade.tachiyomi.core.backup.BackupConst
import eu.kanade.tachiyomi.core.backup.BackupIgnoredItem
import eu.kanade.tachiyomi.core.backup.BackupRestoreCheck
import eu.kanade.tachiyomi.core.backup.BackupRestoreReport
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class SettingsBackupViewModelTest {
    private val runner = FakeBackupRunner()
    private val exporter = FakeDatabaseExporter()

    @Test
    fun `the create dialog ticks j2k's defaults, everything but sensitive settings`() {
        val viewModel = SettingsBackupViewModel(runner, exporter)

        viewModel.onAction(SettingsBackupAction.CreateRequested)

        idle()
        val options = viewModel.state.value.createOptions!!

        assertEquals(SettingsBackupOption.entries.toSet() - SettingsBackupOption.PRIVATE_SETTINGS, options)
        // J2K's dialog also ticks all read series, so a manual backup is BACKUP_ALL plus read series.
        assertEquals(BackupConst.BACKUP_ALL or BackupConst.BACKUP_READ_MANGA, options.toBackupFlags())
    }

    @Test
    fun `library entries stay ticked and sensitive settings add the private flag`() {
        val viewModel = SettingsBackupViewModel(runner, exporter)

        viewModel.onAction(SettingsBackupAction.CreateRequested)
        viewModel.onAction(SettingsBackupAction.CreateOptionChanged(SettingsBackupOption.LIBRARY_ENTRIES, false))
        viewModel.onAction(SettingsBackupAction.CreateOptionChanged(SettingsBackupOption.HISTORY, false))
        viewModel.onAction(SettingsBackupAction.CreateOptionChanged(SettingsBackupOption.PRIVATE_SETTINGS, true))
        viewModel.onAction(SettingsBackupAction.CreateConfirmed)
        viewModel.onAction(SettingsBackupAction.CreateDocumentChosen("content://backup"))

        val expected =
            BackupConst.BACKUP_ALL or BackupConst.BACKUP_READ_MANGA or BackupConst.BACKUP_PRIVATE_PREFS and
                BackupConst.BACKUP_HISTORY.inv()

        assertEquals(listOf("content://backup" to expected), runner.created)
        idle()
        assertNull(viewModel.state.value.createOptions)
    }

    @Test
    fun `backing out of the file creator writes nothing`() {
        val viewModel = SettingsBackupViewModel(runner, exporter)

        viewModel.onAction(SettingsBackupAction.CreateRequested)
        viewModel.onAction(SettingsBackupAction.CreateConfirmed)
        viewModel.onAction(SettingsBackupAction.CreateDocumentChosen(null))

        assertTrue(runner.created.isEmpty())
    }

    @Test
    fun `restore asks what to restore and passes j2k's restore flags`() {
        val viewModel = SettingsBackupViewModel(runner, exporter)

        viewModel.onAction(SettingsBackupAction.RestoreFileChosen("content://file.tachibk"))
        idle()
        assertEquals(SettingsRestoreOption.entries.toSet(), viewModel.state.value.restoreOptions)
        viewModel.onAction(SettingsBackupAction.RestoreOptionChanged(SettingsRestoreOption.APP_SETTINGS, false))
        viewModel.onAction(SettingsBackupAction.RestoreConfirmed)

        assertEquals(
            listOf("content://file.tachibk" to (BackupConst.RESTORE_ALL and BackupConst.RESTORE_APP_PREFS.inv())),
            runner.restored,
        )
        idle()
        assertNull(viewModel.state.value.restoreUri)
    }

    @Test
    fun `the picked file's missing sources and trackers reach the restore dialog`() {
        val check = BackupRestoreCheck(missingSources = listOf("MangaDex"), missingTrackers = listOf("AniList"))

        runner.checkResult = SettingsRestoreCheck.Ready(check)
        val viewModel = SettingsBackupViewModel(runner, exporter)

        viewModel.onAction(SettingsBackupAction.RestoreFileChosen("content://file.tachibk"))
        idle()

        assertEquals("content://file.tachibk", viewModel.state.value.restoreUri)
        assertEquals(check, viewModel.state.value.restoreCheck)
        viewModel.onAction(SettingsBackupAction.DialogDismissed)
        idle()
        assertNull(viewModel.state.value.restoreUri)
        assertTrue(runner.restored.isEmpty())
    }

    @Test
    fun `a file j2k refuses opens no restore dialog and restores nothing`() {
        runner.checkResult = SettingsRestoreCheck.Empty
        val viewModel = SettingsBackupViewModel(runner, exporter)

        viewModel.onAction(SettingsBackupAction.RestoreFileChosen("content://empty.tachibk"))
        idle()

        assertNull(viewModel.state.value.restoreUri)
        assertEquals(SettingsRestoreCheck.Empty, viewModel.state.value.rejectedRestore)
        viewModel.onAction(SettingsBackupAction.DialogDismissed)
        idle()
        assertNull(viewModel.state.value.rejectedRestore)
        assertTrue(runner.restored.isEmpty())
    }

    @Test
    fun `backing out of the file picker checks nothing`() {
        runner.checkResult = SettingsRestoreCheck.Invalid("bad")
        val viewModel = SettingsBackupViewModel(runner, exporter)

        viewModel.onAction(SettingsBackupAction.RestoreFileChosen(null))
        idle()

        assertNull(viewModel.state.value.rejectedRestore)
        assertNull(viewModel.state.value.restoreUri)
    }

    @Test
    fun `a start while a job runs shows the busy message and opens no dialog`() {
        runner.status.value = SettingsBackupStatus.Restoring
        val viewModel = SettingsBackupViewModel(runner, exporter)

        viewModel.onAction(SettingsBackupAction.CreateRequested)
        idle()

        assertNull(viewModel.state.value.createOptions)
        assertTrue(viewModel.state.value.isBusyMessageVisible)
    }

    @Test
    fun `the restore report reaches the page and dismissing clears it`() {
        val viewModel = SettingsBackupViewModel(runner, exporter)
        val report =
            BackupRestoreReport(
                restoredWorks = 3,
                restoredCategories = 1,
                restoredChapters = 9,
                restoredHistoryEntries = 0,
                restoredTracks = 0,
                ignored = listOf(BackupIgnoredItem(location = "manga[2]", reason = "unknown source")),
            )

        runner.status.value = SettingsBackupStatus.Restored(report)
        idle()
        assertEquals(SettingsBackupStatus.Restored(report), viewModel.state.value.status)

        viewModel.onAction(SettingsBackupAction.ResultDismissed)
        idle()
        assertEquals(SettingsBackupStatus.Idle, viewModel.state.value.status)
    }

    @Test
    fun `the automatic backup rows write j2k's keys and mark changes`() {
        val context = RuntimeEnvironment.getApplication()
        val shared = context.getSharedPreferences("settings-backup-${System.nanoTime()}", Context.MODE_PRIVATE)
        val preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        assertEquals(SettingsBackupState().choices, viewModel.state.value.backup.choices)
        assertEquals(preferences.backupInterval().key(), SettingsBackupChoice.INTERVAL.item.key)
        assertEquals(preferences.numberOfBackups().key(), SettingsBackupChoice.SLOTS.item.key)
        assertEquals(preferences.backupsDirectory().key(), SettingsBackupItems.location.key)

        viewModel.onEvent(SettingsEvent.BackupChoiceChanged(SettingsBackupChoice.INTERVAL, 24))
        viewModel.onEvent(SettingsEvent.BackupChoiceChanged(SettingsBackupChoice.SLOTS, 4))

        assertEquals(24, preferences.backupInterval().get())
        assertEquals(4, preferences.numberOfBackups().get())
        assertTrue(viewModel.state.value.backup.isAutomatic)
        assertTrue(SettingsBackupItems.interval.key in viewModel.state.value.modifiedKeys)

        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsBackupItems.slots.key))
        assertEquals(2, preferences.numberOfBackups().get())
    }

    @Test
    fun `j2k's default file path warns of the fallback until a folder is picked`() {
        val context = RuntimeEnvironment.getApplication()
        val shared = context.getSharedPreferences("settings-backup-${System.nanoTime()}", Context.MODE_PRIVATE)
        val preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        assertTrue(viewModel.state.value.backup.isFileLocation)

        viewModel.onEvent(
            SettingsEvent
                .BackupLocationChanged("content://com.android.externalstorage.documents/tree/primary%3ABackups"),
        )

        assertFalse(viewModel.state.value.backup.isFileLocation)
        assertEquals("primary:Backups", viewModel.state.value.backup.location)
    }

    @Test
    fun `export writes to the picked document and names the file as j2k`() {
        val viewModel = SettingsBackupViewModel(runner, exporter)

        viewModel.onAction(SettingsBackupAction.ExportRequested)
        viewModel.onAction(SettingsBackupAction.ExportDocumentChosen("content://tachiyomi.db"))
        idle()

        assertEquals("tachiyomi_2026-12-18_10-30.db", viewModel.databaseFileName())
        assertEquals(listOf("content://tachiyomi.db"), exporter.exported)
        assertFalse(viewModel.state.value.isExportBusyMessageVisible)
    }

    @Test
    fun `backing out of the export's file creator exports nothing`() {
        val viewModel = SettingsBackupViewModel(runner, exporter)

        viewModel.onAction(SettingsBackupAction.ExportRequested)
        viewModel.onAction(SettingsBackupAction.ExportDocumentChosen(null))

        assertTrue(exporter.exported.isEmpty())
    }

    @Test
    fun `an export asked for while one runs shows its message again`() {
        exporter.status.value = SettingsExportStatus.Exporting
        val viewModel = SettingsBackupViewModel(runner, exporter)

        viewModel.onAction(SettingsBackupAction.ExportRequested)
        idle()
        assertTrue(viewModel.state.value.isExportBusyMessageVisible)

        viewModel.onAction(SettingsBackupAction.BusyMessageShown)
        idle()
        assertFalse(viewModel.state.value.isExportBusyMessageVisible)
    }

    @Test
    fun `the export's result reaches the page and showing it clears it`() {
        val viewModel = SettingsBackupViewModel(runner, exporter)

        exporter.status.value = SettingsExportStatus.Failed("disk full")
        idle()
        assertEquals(SettingsExportStatus.Failed("disk full"), viewModel.state.value.export)

        viewModel.onAction(SettingsBackupAction.ExportResultShown)
        idle()
        assertEquals(SettingsExportStatus.Idle, viewModel.state.value.export)
    }

    // The page's state merges the runner's on the main looper, which Robolectric runs only when asked.
    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
}
