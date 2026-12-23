package eu.kanade.tachiyomi.ui.main

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import eu.kanade.tachiyomi.App
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.LocalFoldArea
import eu.kanade.tachiyomi.core.ui.components.foldAreas
import eu.kanade.tachiyomi.data.library.update.dismissNewChapters
import eu.kanade.tachiyomi.data.notification.NotificationPermission
import eu.kanade.tachiyomi.locale.AppLocale
import eu.kanade.tachiyomi.ui.security.canUseAppLock
import eu.kanade.tachiyomi.ui.security.setSecure
import eu.kanade.tachiyomi.ui.security.showUnlockPrompt
import kotlinx.coroutines.launch
import java.io.IOException

// A FragmentActivity because the system unlock prompt of androidx.biometric runs in a fragment.
class MainActivity : FragmentActivity() {
    private val destinationRequests = MainDestinationRequests()

    private val appLock by lazy { (application as App).graph.appLock }

    private val notificationPrompt =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (!isGranted) Toast.makeText(this, R.string.notifications_recommended, Toast.LENGTH_LONG).show()
        }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(DisplayScale.wrapBaseContext(AppLocale.wrapBaseContext(newBase)))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val graph = (application as App).graph

        graph.settingsUnlockPrompt.attach(this)

        // A recreated activity keeps its back stack; only a fresh start follows the intent.
        if (savedInstanceState == null && isOpenedByExtension(intent)) {
            // The extension opens the app again with its own search, so this empty start leaves.
            finish()

            return
        }

        if (savedInstanceState == null) handleIntent(intent)

        // Collected for the whole life of the activity so the flag is set before the recents thumbnail is taken.
        // J2K refreshes the launcher shortcuts each time the app opens.
        lifecycleScope.launch { graph.appShortcuts.update() }

        askForNotifications(graph.notificationPermission)

        lifecycleScope.launch {
            appLock.secureScreenState.collect { isSecure -> window.setSecure(isSecure) }
        }

        val folds = foldAreas(this)

        setContent {
            val isLocked by appLock.lockedState.collectAsStateWithLifecycle()
            val fold by folds.collectAsStateWithLifecycle(initialValue = null)

            CompositionLocalProvider(LocalFoldArea provides fold) {
                MainScreen(
                    graph = graph,
                    destinationRequests = destinationRequests,
                    isLocked = isLocked,
                    onUnlock = ::promptUnlock,
                )
            }
        }
    }

    override fun onDestroy() {
        (application as App).graph.settingsUnlockPrompt.detach(this)
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()

        (application as App).graph.extensionOpenCheck.onAppOpened()

        if (appLock.onForeground(canAuthenticate = canUseAppLock())) promptUnlock()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        if (!isOpenedByExtension(intent)) handleIntent(intent)
    }

    private fun offerAppUpdate(intent: Intent) {
        if (!intent.getBooleanExtra(EXTRA_SHOW_APP_UPDATE, false)) return

        val check = (application as App).graph.appUpdateCheck

        lifecycleScope.launch {
            try {
                check.run(isUserPrompt = true)
            } catch (error: IOException) {
                Log.w(TAG, "Cannot read the update the notification offered", error)
            }
        }
    }

    private fun dismissOpenedNewChapters(intent: Intent) {
        val path = intent.getStringExtra(EXTRA_ENTRY_PATH) ?: return

        if (intent.getBooleanExtra(EXTRA_DISMISS_NEW_CHAPTERS, false)) {
            dismissNewChapters(WorkKey(sourceId = intent.getLongExtra(EXTRA_SOURCE_ID, 0L), path = path))
        }
    }

    // Android 13 posts nothing until the user allows it, so the app asks when J2K does.
    private fun askForNotifications(permission: NotificationPermission) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                permission.needs().collect { isForced ->
                    val isGranted =
                        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

                    if (permission.claimPrompt(isGranted = isGranted, isForced = isForced)) {
                        notificationPrompt.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
        }
    }

    private fun promptUnlock() {
        appLock.onPromptShown()
        showUnlockPrompt(
            onSuccess = appLock::onUnlocked,
            onDismiss = {
                appLock.onPromptFailed()
                // J2K closes the app when the user backs out of the prompt.
                finishAffinity()
            },
            onError = appLock::onPromptFailed,
        )
    }

    private fun isOpenedByExtension(intent: Intent): Boolean {
        val links = (application as App).graph.extensionLinks
        val link = intent.toDeepLinkIntent().textForExtensions()?.let(links::intentFor)

        return try {
            link?.let(::startActivity)
            link != null
        } catch (error: ActivityNotFoundException) {
            Log.w(TAG, "The extension that handles the shared link is gone", error)
            false
        } catch (error: SecurityException) {
            Log.w(TAG, "The extension refused the shared link", error)
            false
        }
    }

    private fun handleIntent(intent: Intent) {
        val link = intent.toDeepLinkIntent()
        val requests = (application as App).graph.deepLinkRequests

        dismissOpenedNewChapters(intent)
        offerAppUpdate(intent)

        // A series shortcut reads the database for its next chapter; the shell shows the request once it is ready.
        lifecycleScope.launch { requests.resolve(link)?.let(destinationRequests::request) }
    }

    private companion object {
        const val TAG = "MainActivity"
    }
}
