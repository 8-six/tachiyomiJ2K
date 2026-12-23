package eu.kanade.tachiyomi.ui.main

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import eu.kanade.tachiyomi.App
import eu.kanade.tachiyomi.locale.AppLocale
import eu.kanade.tachiyomi.ui.security.canUseAppLock
import eu.kanade.tachiyomi.ui.security.setSecure
import eu.kanade.tachiyomi.ui.security.showUnlockPrompt
import kotlinx.coroutines.launch

// A FragmentActivity because the system unlock prompt of androidx.biometric runs in a fragment.
class MainActivity : FragmentActivity() {
    private val destinationRequests = MainDestinationRequests()

    private val appLock by lazy { (application as App).graph.appLock }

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

        lifecycleScope.launch {
            appLock.secureScreenState.collect { isSecure -> window.setSecure(isSecure) }
        }

        setContent {
            val isLocked by appLock.lockedState.collectAsStateWithLifecycle()

            MainScreen(
                graph = graph,
                destinationRequests = destinationRequests,
                isLocked = isLocked,
                onUnlock = ::promptUnlock,
            )
        }
    }

    override fun onDestroy() {
        (application as App).graph.settingsUnlockPrompt.detach(this)
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()

        if (appLock.onForeground(canAuthenticate = canUseAppLock())) promptUnlock()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        if (!isOpenedByExtension(intent)) handleIntent(intent)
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
        val text = intent.toDeepLinkIntent().textForExtensions() ?: return false
        val link = (application as App).graph.extensionLinks.intentFor(text) ?: return false

        return try {
            startActivity(link)
            true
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

        // A series shortcut reads the database for its next chapter; the shell shows the request once it is ready.
        lifecycleScope.launch { requests.resolve(link)?.let(destinationRequests::request) }
    }

    private companion object {
        const val TAG = "MainActivity"
    }
}
