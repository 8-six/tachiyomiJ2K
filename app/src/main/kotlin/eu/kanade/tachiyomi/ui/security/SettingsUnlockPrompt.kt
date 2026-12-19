package eu.kanade.tachiyomi.ui.security

import androidx.fragment.app.FragmentActivity
import eu.kanade.tachiyomi.feature.settings.state.SettingsAuthenticator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference

/**
 * Answers the settings' unlock requests with the system prompt over the activity on screen. The activity attaches
 * itself while it lives; with none, nothing can confirm the change, so it is refused. [appLock] knows the prompt is
 * up, as J2K's `isAuthenticating`, so the credential screen sending the app to the background does not lock it.
 */
class SettingsUnlockPrompt(
    private val appLock: AppLock,
) : SettingsAuthenticator {
    private var host: WeakReference<FragmentActivity>? = null

    fun attach(activity: FragmentActivity) {
        host = WeakReference(activity)
    }

    fun detach(activity: FragmentActivity) {
        if (host?.get() === activity) host = null
    }

    override suspend fun authenticate(titleRes: Int): Boolean =
        withContext(Dispatchers.Main) {
            val activity = host?.get()

            when {
                activity == null -> false

                // J2K lets the change through where no biometric or credential is set up.
                !activity.canUseAppLock() -> true

                else -> confirm(activity, activity.getString(titleRes))
            }
        }

    private suspend fun confirm(
        activity: FragmentActivity,
        title: String,
    ): Boolean {
        appLock.onPromptShown()

        val isConfirmed =
            try {
                activity.awaitConfirmation(title)
            } finally {
                appLock.onPromptFailed()
            }

        // Passing the prompt proves the user is here, as an unlock does.
        if (isConfirmed) appLock.onUnlocked()

        return isConfirmed
    }
}
