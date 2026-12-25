package eu.kanade.tachiyomi.di

import android.app.Application
import androidx.compose.runtime.Stable
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import eu.kanade.tachiyomi.appwidget.UpdatesWidgetLoader
import eu.kanade.tachiyomi.appwidget.UpdatesWidgetLockSync
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.legacy.LegacyImport
import eu.kanade.tachiyomi.core.data.merge.MergedCovers
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.backup.AppBackupRunner
import eu.kanade.tachiyomi.data.backup.BackupScheduler
import eu.kanade.tachiyomi.data.download.DownloadCoordinator
import eu.kanade.tachiyomi.data.download.DownloadFolderFollower
import eu.kanade.tachiyomi.data.entry.CoverChoicePrefetch
import eu.kanade.tachiyomi.data.extension.ExtensionOpenCheck
import eu.kanade.tachiyomi.data.extension.ExtensionStartup
import eu.kanade.tachiyomi.data.extension.PreferencesExtensionRepoStore
import eu.kanade.tachiyomi.data.library.update.LibraryUpdateScheduler
import eu.kanade.tachiyomi.data.library.update.NewChaptersRead
import eu.kanade.tachiyomi.data.local.LocalNovelKindRepair
import eu.kanade.tachiyomi.data.notification.IncognitoNotification
import eu.kanade.tachiyomi.data.notification.NotificationPermission
import eu.kanade.tachiyomi.data.shortcut.AppShortcuts
import eu.kanade.tachiyomi.data.track.EnhancedAutoTracker
import eu.kanade.tachiyomi.data.updater.AppUpdateCheck
import eu.kanade.tachiyomi.data.updater.AppUpdateScheduler
import eu.kanade.tachiyomi.extension.AndroidExtensionPackages
import eu.kanade.tachiyomi.extension.ExtensionInstallCoordinator
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.ExtensionRepoClient
import eu.kanade.tachiyomi.extension.ExtensionTrust
import eu.kanade.tachiyomi.extension.PrivateExtensionInstaller
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.novel.NovelPluginManager
import eu.kanade.tachiyomi.extension.update.ExtensionUpdateWorkerFactory
import eu.kanade.tachiyomi.feature.manga.state.EntryLinks
import eu.kanade.tachiyomi.feature.settings.state.CrashLogDumper
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.novel.plugins.NovelPluginStorage
import eu.kanade.tachiyomi.ui.importlegacy.LegacyImportViewModel
import eu.kanade.tachiyomi.ui.main.DeepLinkRequests
import eu.kanade.tachiyomi.ui.main.ExtensionLinks
import eu.kanade.tachiyomi.ui.main.MainViewModel
import eu.kanade.tachiyomi.ui.main.NextChapterRoutes
import eu.kanade.tachiyomi.ui.security.AppLock
import eu.kanade.tachiyomi.ui.security.SettingsUnlockPrompt
import eu.kanade.tachiyomi.ui.updater.AppUpdateViewModel
import kotlinx.coroutines.CoroutineScope

@Stable
@Suppress("ComplexInterface") // The root graph exposes each application-scoped entry point.
@DependencyGraph(AppScope::class)
interface AppGraph {
    val mainViewModel: MainViewModel

    val legacyImportViewModel: LegacyImportViewModel

    val extensionStartup: ExtensionStartup

    val extensionOpenCheck: ExtensionOpenCheck

    val extensionManager: ExtensionManager

    val extensionPackages: AndroidExtensionPackages

    val novelPluginManager: NovelPluginManager

    val extensionUpdateWorkerFactory: ExtensionUpdateWorkerFactory

    val appWorkerFactory: AppWorkerFactory

    val downloadManager: DownloadManager

    val downloadCoordinator: DownloadCoordinator

    val downloadFolderFollower: DownloadFolderFollower

    val libraryUpdateScheduler: LibraryUpdateScheduler

    val backupScheduler: BackupScheduler

    val backupRunner: AppBackupRunner

    val appUpdateScheduler: AppUpdateScheduler

    val appUpdateViewModel: AppUpdateViewModel

    val appUpdateCheck: AppUpdateCheck

    val extensionRepoClient: ExtensionRepoClient

    val extensionRepoStore: PreferencesExtensionRepoStore

    val extensionInstallCoordinator: ExtensionInstallCoordinator

    val privateExtensionInstaller: PrivateExtensionInstaller

    val extensionTrust: ExtensionTrust

    val sourceRegistry: SourceRegistry

    val mergedCovers: MergedCovers

    val entryLinks: EntryLinks

    val novelPluginStorage: NovelPluginStorage

    val legacyImport: LegacyImport

    val libraryEditing: LibraryEditingRepository

    val networkHelper: NetworkHelper

    val localNovelKindRepair: LocalNovelKindRepair

    val appLock: AppLock

    val settingsUnlockPrompt: SettingsUnlockPrompt

    val appShortcuts: AppShortcuts

    val deepLinkRequests: DeepLinkRequests

    val extensionLinks: ExtensionLinks
    val nextChapterRoutes: NextChapterRoutes

    val updatesWidgetLoader: UpdatesWidgetLoader

    val updatesWidgetLockSync: UpdatesWidgetLockSync

    @ApplicationScope
    val applicationScope: CoroutineScope

    val newChaptersRead: NewChaptersRead

    val notificationPermission: NotificationPermission

    val incognitoNotification: IncognitoNotification

    val enhancedAutoTracker: EnhancedAutoTracker

    val crashLogDumper: CrashLogDumper

    val coverChoicePrefetch: CoverChoicePrefetch

    val preferences: Preferences

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides application: Application,
        ): AppGraph
    }
}
