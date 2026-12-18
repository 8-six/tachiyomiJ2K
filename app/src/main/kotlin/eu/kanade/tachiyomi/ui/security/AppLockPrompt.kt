package eu.kanade.tachiyomi.ui.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import eu.kanade.tachiyomi.R

// J2K's authenticators: a weak biometric or the device PIN, pattern or password.
private const val AUTHENTICATORS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

/** Whether a biometric or the device credential can unlock the app, which J2K requires to keep the lock on. */
fun Context.canUseAppLock(): Boolean =
    BiometricManager.from(this).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS

/**
 * Shows the system unlock prompt. [onDismiss] runs when the user backs out, where J2K closes the app; any other
 * error goes to [onError] so the lock screen can offer the prompt again.
 */
fun FragmentActivity.showUnlockPrompt(
    onSuccess: () -> Unit,
    onDismiss: () -> Unit,
    onError: () -> Unit,
) {
    val callback =
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(
                errorCode: Int,
                errString: CharSequence,
            ) {
                when (errorCode) {
                    BiometricPrompt.ERROR_USER_CANCELED, BiometricPrompt.ERROR_NEGATIVE_BUTTON -> onDismiss()
                    else -> onError()
                }
            }
        }

    val info =
        BiometricPrompt.PromptInfo
            .Builder()
            .setTitle(getString(R.string.unlock_library))
            .setAllowedAuthenticators(AUTHENTICATORS)
            .build()

    BiometricPrompt(this, ContextCompat.getMainExecutor(this), callback).authenticate(info)
}
